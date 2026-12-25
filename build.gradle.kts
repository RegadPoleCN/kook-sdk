import org.jetbrains.dokka.gradle.DokkaExtension
import org.jetbrains.dokka.gradle.tasks.DokkaGeneratePublicationTask
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.dokka) apply false
    alias(libs.plugins.dokka.javadoc) apply false
    alias(libs.plugins.nmcp) apply false
    alias(libs.plugins.nmcp.aggregation)
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.kover) apply false
}

val jdkVersion = 21

// 参与发布的模块。kook-bom 是 java-platform，不走 sources/javadoc jar。
val publishableModules = setOf(
    "kook-core",
    "kook-http",
    "kook-gateway",
    "kook-webhook",
    "kook-framework",
    "kook-java",
    "kook-bom",
)

val kotlinJavadocModules = setOf(
    "kook-core",
    "kook-http",
    "kook-gateway",
    "kook-webhook",
    "kook-framework",
)

// Maven Central 发布凭据的 Gradle property 名。
// 本地写在用户级 gradle.properties；CI 用 ORG_GRADLE_PROJECT_* 环境变量映射到同名属性。
val releaseCredentialPropertyNames = listOf(
    "mavenCentralUsername",
    "mavenCentralPassword",
    "signingKey",
    "signingPassword",
)

nmcpAggregation {
    centralPortal {
        username.set(providers.gradleProperty("mavenCentralUsername"))
        password.set(providers.gradleProperty("mavenCentralPassword"))
        publishingType.set("AUTOMATIC")
        publicationName.set("kook-sdk:$version")
    }
}

dependencies {
    publishableModules.forEach { add("nmcpAggregation", project(":$it")) }
}

tasks.register("checkPublishingCredentials") {
    group = "publishing"
    description = "Reports whether the Gradle properties required for Maven Central publishing are configured (never prints values)"
    doLast {
        releaseCredentialPropertyNames.forEach { propertyName ->
            val state = if (providers.gradleProperty(propertyName).isPresent) "已配置" else "未配置"
            println("$propertyName: $state")
        }
    }
}

gradle.taskGraph.whenReady {
    val targetsCentral = allTasks.any { task ->
        task.name.contains("ToCentralPortal") || task.name.contains("ToCentralSnapshots")
    }
    if (targetsCentral) {
        val missing = releaseCredentialPropertyNames.filter { !providers.gradleProperty(it).isPresent }
        if (missing.isNotEmpty()) {
            throw GradleException("无法向 Maven Central 发布：缺少 Gradle property " + missing.joinToString(", ") + "。本地请写入用户级 gradle.properties；CI 请通过 ORG_GRADLE_PROJECT_* 环境变量提供。详见 docs/development.md 的「发布」一节。")
        }
    }
}

subprojects {
    group = rootProject.group
    version = rootProject.version

    plugins.withId("org.jetbrains.kotlin.jvm") {
        extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension>("kotlin") {
            jvmToolchain(jdkVersion)
            compilerOptions {
                jvmTarget.set(JvmTarget.JVM_21)
                freeCompilerArgs.addAll("-jvm-default=no-compatibility")
                // 全部 Kotlin 模块开启显式 API 模式
            }
        }

        // detekt 只做最低限度的默认规则检查，先产出基线报告，不因告警失败。
        apply(plugin = "io.gitlab.arturbosch.detekt")
        extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension>("detekt") {
            buildUponDefaultConfig = true
            ignoreFailures = true
            parallel = true
        }
        tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
            reports {
                html.required.set(true)
                xml.required.set(true)
            }
        }
        tasks.named("check") {
            dependsOn("detekt")
        }
    }

    plugins.withId("org.jetbrains.dokka") {
        val kdocSourceDirectory = layout.projectDirectory.dir("src/main/kotlin")
        val kdocRemoteUrl = uri("https://github.com/RegadPoleCN/kook-sdk/blob/main/$name/src/main/kotlin")
        extensions.configure<DokkaExtension>("dokka") {
            dokkaSourceSets.named("main") {
                sourceLink {
                    localDirectory.set(kdocSourceDirectory)
                    remoteUrl.set(kdocRemoteUrl)
                    remoteLineSuffix.set("#L")
                }
            }
        }
    }

    plugins.withId("java-library") {
        extensions.configure<JavaPluginExtension>("java") {
            toolchain.languageVersion.set(JavaLanguageVersion.of(jdkVersion))
        }
        tasks.withType<JavaCompile>().configureEach {
            options.encoding = "UTF-8"
            options.release.set(jdkVersion)
        }
        tasks.withType<Javadoc>().configureEach {
            destinationDirectory.set(layout.buildDirectory.dir("javadoc"))
            // Gradle 会预建 outputDirectory；受限 ACL 下 Javadoc 对已存在目录的 canWrite 会误报。
            // 把 Javadoc 的 -d 指向它自己创建的新目录，生成后由 doLast 拷回标准位置。
            val relocatedJavadoc = layout.buildDirectory.dir("javadoc-relocated")
            (options as StandardJavadocDocletOptions).setDestinationDirectory(relocatedJavadoc.get().asFile)
            doFirst { relocatedJavadoc.get().asFile.deleteRecursively() }
            doLast {
                relocatedJavadoc.get().asFile.copyRecursively(destinationDirectory.get().asFile, overwrite = true)
            }
            options.encoding = "UTF-8"
            // 只报真错误，不因为「缺 @param」刷屏——门面方法的语义由 Kotlin 侧 KDoc 承载。
            (options as StandardJavadocDocletOptions).addStringOption("Xdoclint:all,-missing", "-quiet")
        }
    }

    // 测试配置对所有模块生效。kook-java 是纯 Java 模块（没有 kotlin 插件），
    // 如果只在 kotlin.jvm 分支里配 useJUnitPlatform()，它的测试会一个都发现不了。
    plugins.withId("java") {
        tasks.withType<Test>().configureEach {
            useJUnitPlatform()
            systemProperty("file.encoding", "UTF-8")
            testLogging {
                events("failed")
                exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            }
        }

        // Kover 只生成 HTML/XML 覆盖率报告，不设覆盖率门槛。
        apply(plugin = "org.jetbrains.kotlinx.kover")
        tasks.named("check") {
            dependsOn("koverHtmlReport", "koverXmlReport")
        }
    }

    if (name in publishableModules) {
        apply(plugin = "maven-publish")
        apply(plugin = "signing")
        apply(plugin = "com.gradleup.nmcp")

        // 产物形态：普通模块出 jar + sources，所有代码模块都出 javadoc。
        // Kotlin 模块的 javadoc 由 Dokka 生成。
        if (name != "kook-bom") {
            plugins.withId("java") {
                extensions.configure<JavaPluginExtension>("java") {
                    withSourcesJar()
                }
            }
        }
        if (name == "kook-java") {
            plugins.withId("java") {
                extensions.configure<JavaPluginExtension>("java") {
                    withJavadocJar()
                }
            }
        }

        if (name in kotlinJavadocModules) {
            plugins.withId("org.jetbrains.dokka-javadoc") {
                val dokkaJavadoc = tasks.named<DokkaGeneratePublicationTask>("dokkaGeneratePublicationJavadoc")
                tasks.register<Jar>("dokkaJavadocJar") {
                    description = "A Javadoc JAR containing Dokka Javadoc"
                    from(dokkaJavadoc.flatMap { it.outputDirectory })
                    archiveClassifier.set("javadoc")
                }
            }
        }

        afterEvaluate {
            extensions.configure<PublishingExtension>("publishing") {
                publications {
                    create<MavenPublication>("maven") {
                        // kook-bom 是 java-platform，组件名是 javaPlatform。
                        // 注意这里不能用裸 name——在 MavenPublication 块里它指 publication 名。
                        from(components[if (project.name == "kook-bom") "javaPlatform" else "java"])
                        if (project.name in kotlinJavadocModules) {
                            artifact(tasks.named("dokkaJavadocJar"))
                        }
                        pom {
                            name.set("kook-sdk :: " + project.name)
                            description.set("KOOK（开黑啦）机器人 SDK —— " + project.name)
                            url.set("https://github.com/RegadPoleCN/kook-sdk")
                            licenses {
                                license {
                                    name.set("GNU Affero General Public License v3.0 or later")
                                    url.set("https://www.gnu.org/licenses/agpl-3.0.txt")
                                    distribution.set("repo")
                                }
                            }
                            developers {
                                developer {
                                    id.set("RegadPoleCN")
                                    name.set("RegadPoleCN")
                                }
                            }
                            scm {
                                connection.set("scm:git:https://github.com/RegadPoleCN/kook-sdk.git")
                                developerConnection.set("scm:git:ssh://git@github.com/RegadPoleCN/kook-sdk.git")
                                url.set("https://github.com/RegadPoleCN/kook-sdk")
                            }
                        }
                    }
                }

                repositories {
                    // 本地暂存库：publishAllPublicationsToStagingRepository 后直接检查产物，
                    // 也是 Maven Central Portal 手工上传的输入目录。
                    maven {
                        name = "staging"
                        url = uri(layout.buildDirectory.dir("staging-repo"))
                    }
                }
            }

            // 签名：凭据来自 Gradle property。本地放在用户级 gradle.properties，CI 通过
            // ORG_GRADLE_PROJECT_* 环境变量注入；不要把值写进项目文件或命令行参数。
            extensions.configure<org.gradle.plugins.signing.SigningExtension>("signing") {
                val signingKey = providers.gradleProperty("signingKey")
                val signingPassword = providers.gradleProperty("signingPassword")
                if (signingKey.isPresent && signingPassword.isPresent) {
                    useInMemoryPgpKeys(signingKey.get(), signingPassword.get())
                    sign(extensions.getByType<PublishingExtension>().publications)
                }
            }
        }
    }
}

tasks.register<Sync>("kdocSite") {
    group = "documentation"
    description = "Generates the standalone KDoc documentation site under build/kdoc-site"
    into(layout.buildDirectory.dir("kdoc-site"))
    from(layout.projectDirectory.dir("docs/kdoc"))
    kotlinJavadocModules.forEach { moduleName ->
        dependsOn(":$moduleName:dokkaGeneratePublicationHtml")
        from(project(":$moduleName").layout.buildDirectory.dir("dokka/html")) {
            into(moduleName)
        }
    }
}

tasks.register<Exec>("checkKdoc") {
    group = "verification"
    description = "Checks the generated standalone KDoc site under build/kdoc-site"
    dependsOn("kdocSite")
    commandLine("node", "tools/check-kdoc.mjs")
}

tasks.register<Exec>("checkDocs") {
    group = "verification"
    description = "Checks relative links and anchors in README.md and docs/*.md"
    commandLine("node", "tools/check-docs.mjs")
}

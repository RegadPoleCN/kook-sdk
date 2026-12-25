import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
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

subprojects {
    group = rootProject.group
    version = rootProject.version

    plugins.withId("org.jetbrains.kotlin.jvm") {
        extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension>("kotlin") {
            jvmToolchain(jdkVersion)
            compilerOptions {
                jvmTarget.set(JvmTarget.JVM_21)
                freeCompilerArgs.addAll("-jvm-default=no-compatibility")
                // 显式 API 模式由 kook-core 单独开启；其余模块内部实现不需要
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
    }

    if (name in publishableModules) {
        apply(plugin = "maven-publish")
        apply(plugin = "signing")

        // 产物形态：普通模块出 jar + sources；kook-java 额外出真正的 javadoc。
        // Kotlin 模块的 javadoc 需要 Dokka，发布前再接。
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

        afterEvaluate {
            extensions.configure<PublishingExtension>("publishing") {
                publications {
                    create<MavenPublication>("maven") {
                        // kook-bom 是 java-platform，组件名是 javaPlatform。
                        // 注意这里不能用裸 name——在 MavenPublication 块里它指 publication 名。
                        from(components[if (project.name == "kook-bom") "javaPlatform" else "java"])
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

            // 签名：只有提供了 GPG 参数时才启用，本地构建不受影响。
            //   ./gradlew publish -PsigningKey=... -PsigningPassword=...
            extensions.configure<org.gradle.plugins.signing.SigningExtension>("signing") {
                val key = providers.gradleProperty("signingKey").orNull
                val password = providers.gradleProperty("signingPassword").orNull
                if (key != null && password != null) {
                    useInMemoryPgpKeys(key, password)
                    sign(extensions.getByType<PublishingExtension>().publications)
                }
            }
        }
    }
}

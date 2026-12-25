plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.dokka)
    alias(libs.plugins.dokka.javadoc)
    `java-library`
}

dependencies {
    api(project(":kook-http"))
    implementation(libs.kotlinx.coroutines.core)
    api(libs.slf4j.api)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlinx.coroutines.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}

kotlin {
    explicitApi()
}

// 真实 KOOK API 冒烟测试：单独源集，默认不进 build。
val integrationTest = sourceSets.create("integrationTest") {
    compileClasspath += sourceSets["main"].output + configurations["testRuntimeClasspath"]
    runtimeClasspath += output + compileClasspath
}

val integrationTestImplementation = configurations.findByName("integrationTestImplementation")
    ?: configurations.create("integrationTestImplementation")
val integrationTestRuntimeOnly = configurations.findByName("integrationTestRuntimeOnly")
    ?: configurations.create("integrationTestRuntimeOnly")
integrationTestImplementation.extendsFrom(configurations["testImplementation"])
integrationTestRuntimeOnly.extendsFrom(configurations["testRuntimeOnly"])

tasks.register<Test>("integrationTest") {
    description = "真实 KOOK API 网关冒烟测试（需要 KOOK_TOKEN）"
    group = "verification"
    testClassesDirs = integrationTest.output.classesDirs
    classpath = integrationTest.runtimeClasspath
    useJUnitPlatform()
    shouldRunAfter(tasks.named("test"))
}

// 普通测试不跑 @Tag("slow")；压力测试单独用 slowTest。
tasks.test {
    useJUnitPlatform {
        excludeTags("slow")
    }
}

tasks.register<Test>("slowTest") {
    description = "慢速背压压力测试（约 250 秒）"
    group = "verification"
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    useJUnitPlatform {
        includeTags("slow")
    }
    shouldRunAfter(tasks.named("test"))
}

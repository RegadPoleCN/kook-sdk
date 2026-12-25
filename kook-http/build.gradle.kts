plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.dokka)
    alias(libs.plugins.dokka.javadoc)
    `java-library`
}

dependencies {
    api(project(":kook-core"))
    api(libs.okhttp)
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
    description = "真实 KOOK API 冒烟测试（需要 KOOK_TOKEN）"
    group = "verification"
    testClassesDirs = integrationTest.output.classesDirs
    classpath = integrationTest.runtimeClasspath
    useJUnitPlatform()
    shouldRunAfter(tasks.named("test"))
}

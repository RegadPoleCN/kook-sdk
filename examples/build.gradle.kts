plugins {
    id("org.jetbrains.kotlin.jvm") version "2.5.0"
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("top.regadpole.kook:kook-framework:0.1.0-SNAPSHOT")
    implementation("top.regadpole.kook:kook-java:0.1.0-SNAPSHOT")
    implementation("top.regadpole.kook:kook-webhook:0.1.0-SNAPSHOT")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    runtimeOnly("org.slf4j:slf4j-simple:2.0.16")
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("demo.KotlinDemoKt")
}

// Java 示例用单独的 run 任务，避免和 Kotlin 示例抢 mainClass。
tasks.register<JavaExec>("runJava") {
    group = "application"
    description = "运行 Java 门面示例"
    mainClass.set("demo.JavaDemo")
    classpath = sourceSets["main"].runtimeClasspath
}

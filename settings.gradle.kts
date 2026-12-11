rootProject.name = "kook-sdk"

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        mavenCentral()
    }
}

include(
    "kook-core",
    "kook-http",
    "kook-gateway",
    "kook-webhook",
    "kook-framework",
    "kook-java",
    "kook-bom",
)

plugins {
    `java-platform`
}

dependencies {
    constraints {
        api(project(":kook-core"))
        api(project(":kook-http"))
        api(project(":kook-gateway"))
        api(project(":kook-webhook"))
        api(project(":kook-framework"))
        api(project(":kook-java"))
    }
}

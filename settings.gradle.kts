pluginManagement {
    includeBuild("build-logic")
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "messaging-platform"

include(
    "libs:common-web",
    "libs:common-security",
    "libs:grpc-contracts",
    "libs:common-grpc",
    "services:user-service",
    "services:connection-manager",
    "services:chat-history-service",
    "services:message-service",
    "services:groups-channels-service",
    "services:api-gateway",
    "services:web-app-service",
)

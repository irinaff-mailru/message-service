plugins {
    `kotlin-dsl`
}

repositories {
    gradlePluginPortal()
    mavenCentral()
}

// Версии держим синхронными с gradle/libs.versions.toml (springBoot, springDependencyManagement).
dependencies {
    implementation("org.springframework.boot:spring-boot-gradle-plugin:3.3.5")
    implementation("io.spring.dependency-management:io.spring.dependency-management.gradle.plugin:1.1.6")
}

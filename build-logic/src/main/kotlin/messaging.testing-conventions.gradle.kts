import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.getByType

plugins {
    java
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

dependencies {
    "testImplementation"(platform(libs.findLibrary("junit-bom").get()))
    "testImplementation"(libs.findLibrary("junit-jupiter").get())
    "testRuntimeOnly"(libs.findLibrary("junit-platform-launcher").get())

    "testImplementation"(libs.findLibrary("mockito-core").get())
    "testImplementation"(libs.findLibrary("mockito-junit-jupiter").get())

    "testImplementation"(platform(libs.findLibrary("testcontainers-bom").get()))
    "testImplementation"(libs.findLibrary("testcontainers-junit").get())
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    // docker-java (bundled в Testcontainers) по умолчанию обращается к Docker Engine
    // с устаревшей версией API (<=1.43), которую современный Engine (29+, min API 1.44)
    // отвергает 400-м. Фиксируем поддерживаемую версию клиента Docker API.
    systemProperty("api.version", "1.44")
}

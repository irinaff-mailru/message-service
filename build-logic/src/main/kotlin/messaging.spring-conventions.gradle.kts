import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

plugins {
    id("messaging.java-conventions")
    id("messaging.testing-conventions")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

// Spring Boot BOM пинит org.testcontainers:* на свою (старую) версию, несовместимую
// с актуальным Docker Engine. Переопределяем версию Testcontainers из version catalog.
extra["testcontainers.version"] = libs.findVersion("testcontainers").get().requiredVersion

dependencies {
    "testImplementation"("org.springframework.boot:spring-boot-starter-test")
}

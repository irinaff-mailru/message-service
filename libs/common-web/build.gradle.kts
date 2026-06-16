plugins {
    id("messaging.java-conventions")
    id("messaging.testing-conventions")
    alias(libs.plugins.spring.dependency.management)
}

dependencyManagement {
    imports {
        mavenBom("org.springframework.boot:spring-boot-dependencies:${libs.versions.springBoot.get()}")
    }
}

dependencies {
    api("org.springframework:spring-web")
    api("org.springframework:spring-webmvc")
    api("jakarta.validation:jakarta.validation-api")
    api("org.springframework.security:spring-security-core")

    testImplementation("org.springframework.boot:spring-boot-starter-web")
    testImplementation("org.springframework.boot:spring-boot-starter-validation")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
}

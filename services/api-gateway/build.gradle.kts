plugins {
    id("messaging.spring-conventions")
}

dependencyManagement {
    imports {
        mavenBom(libs.spring.cloud.dependencies.get().toString())
    }
}

dependencies {
    implementation(project(":libs:common-security"))

    implementation("org.springframework.cloud:spring-cloud-starter-gateway")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    // Rate limiting (Redis-backed RequestRateLimiter, реактивный клиент).
    implementation("org.springframework.boot:spring-boot-starter-data-redis-reactive")
    // Локальный кэш ответов Gateway (LocalResponseCache использует Caffeine).
    implementation("com.github.ben-manes.caffeine:caffeine")

    testImplementation("org.springframework.boot:spring-boot-starter-webflux")
    testImplementation("org.testcontainers:testcontainers")
}

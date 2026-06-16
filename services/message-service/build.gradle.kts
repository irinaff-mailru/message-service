plugins {
    id("messaging.spring-conventions")
}

dependencies {
    implementation(project(":libs:common-security"))
    implementation(project(":libs:common-web"))

    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-websocket")

    testImplementation("org.testcontainers:testcontainers")
}

plugins {
    id("messaging.spring-conventions")
}

dependencies {
    implementation(project(":libs:common-security"))
    implementation(project(":libs:common-web"))
    implementation(project(":libs:common-grpc"))

    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-websocket")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-data-redis")
    implementation("org.springframework.kafka:spring-kafka")

    testImplementation("org.testcontainers:testcontainers")
    testImplementation("org.testcontainers:kafka")
    testImplementation("org.testcontainers:mongodb")
    testImplementation("org.springframework.kafka:spring-kafka-test")

    // E2E: реальные Connection Manager, Chat History и Groups & Channels рядом с двумя инстансами MS.
    testImplementation(project(":services:connection-manager"))
    testImplementation(project(":services:chat-history-service"))
    testImplementation(project(":services:groups-channels-service"))
    // Доступ к ChatMessageRepository в E2E для проверки анти-fan-out хранения каналов.
    testImplementation("org.springframework.boot:spring-boot-starter-data-mongodb")
}

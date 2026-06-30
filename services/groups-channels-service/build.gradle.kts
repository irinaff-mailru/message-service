plugins {
    id("messaging.spring-conventions")
    alias(libs.plugins.openapi.generator)
}

dependencies {
    implementation(project(":libs:common-web"))
    implementation(project(":libs:common-grpc"))

    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    // Экспорт метрик в Prometheus (/actuator/prometheus) для нагрузочного сравнения БД.
    runtimeOnly("io.micrometer:micrometer-registry-prometheus")

    // Два хранилища, выбор профилем (mongo | postgres).
    implementation("org.springframework.boot:spring-boot-starter-data-mongodb")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.liquibase:liquibase-core")
    runtimeOnly("org.postgresql:postgresql")

    implementation(libs.mapstruct)
    annotationProcessor(libs.mapstruct.processor)
    annotationProcessor(libs.lombok.mapstruct.binding)

    // Требуется сгенерированным кодом (interface-only, generator "spring").
    implementation("io.swagger.core.v3:swagger-annotations:2.2.22")

    testImplementation("org.testcontainers:mongodb")
    testImplementation("org.testcontainers:postgresql")
}

val openApiOutputDir = layout.buildDirectory.dir("generated/openapi")

openApiGenerate {
    generatorName.set("spring")
    inputSpec.set("$projectDir/src/main/resources/openapi/groups-channels-api.yaml")
    outputDir.set(openApiOutputDir.get().asFile.absolutePath)
    apiPackage.set("com.messaging.groups.api")
    modelPackage.set("com.messaging.groups.api.model")
    configOptions.set(
        mapOf(
            "interfaceOnly" to "true",
            "useSpringBoot3" to "true",
            "useTags" to "true",
            "openApiNullable" to "false",
            "skipDefaultInterface" to "false",
        )
    )
}

sourceSets {
    named("main") {
        java.srcDir(openApiOutputDir.map { it.dir("src/main/java") })
    }
}

tasks.named("compileJava") {
    dependsOn("openApiGenerate")
}

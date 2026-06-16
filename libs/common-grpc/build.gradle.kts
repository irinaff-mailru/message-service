plugins {
    id("messaging.java-conventions")
    alias(libs.plugins.spring.dependency.management)
}

dependencyManagement {
    imports {
        mavenBom("org.springframework.boot:spring-boot-dependencies:${libs.versions.springBoot.get()}")
    }
}

dependencies {
    // Контракты и runtime gRPC экспортируем наружу для серверов и клиентов.
    api(project(":libs:grpc-contracts"))
    api(libs.grpc.netty.shaded)

    api("org.springframework:spring-context")
    api("org.springframework.boot:spring-boot")
    api("org.springframework.boot:spring-boot-autoconfigure")
}

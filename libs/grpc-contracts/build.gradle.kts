import com.google.protobuf.gradle.id

plugins {
    id("messaging.java-conventions")
    alias(libs.plugins.protobuf)
}

dependencies {
    // Экспортируем наружу: потребители получают сообщения и сгенерированные gRPC-стабы.
    api(libs.protobuf.java)
    api(libs.grpc.protobuf)
    api(libs.grpc.stub)
    api(libs.javax.annotation.api)
}

protobuf {
    protoc {
        artifact = libs.protoc.get().toString()
    }
    plugins {
        id("grpc") {
            artifact = libs.grpc.protoc.gen.get().toString()
        }
    }
    generateProtoTasks {
        all().forEach { task ->
            task.plugins {
                id("grpc")
            }
        }
    }
}

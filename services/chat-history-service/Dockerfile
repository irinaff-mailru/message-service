# syntax=docker/dockerfile:1
# Контекст сборки — корень репозитория:
#   docker build -f services/chat-history-service/Dockerfile -t chat-history-service .

# ---- build stage ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY gradlew ./
COPY gradle ./gradle
COPY settings.gradle.kts build.gradle.kts ./
COPY build-logic ./build-logic
COPY libs ./libs
COPY services ./services
RUN chmod +x gradlew && ./gradlew --no-daemon :services:chat-history-service:bootJar

# ---- runtime stage ----
FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
RUN useradd -r -u 1001 appuser
COPY --from=build /workspace/services/chat-history-service/build/libs/*.jar app.jar
USER appuser
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

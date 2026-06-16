# syntax=docker/dockerfile:1
# Контекст сборки — корень репозитория:
#   docker build -f services/connection-manager/Dockerfile -t connection-manager .

# ---- build stage ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY gradlew ./
COPY gradle ./gradle
COPY settings.gradle.kts build.gradle.kts ./
COPY build-logic ./build-logic
COPY libs ./libs
COPY services ./services
RUN chmod +x gradlew && ./gradlew --no-daemon :services:connection-manager:bootJar

# ---- runtime stage ----
FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
RUN useradd -r -u 1001 appuser
COPY --from=build /workspace/services/connection-manager/build/libs/*.jar app.jar
USER appuser
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

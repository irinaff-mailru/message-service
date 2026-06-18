# syntax=docker/dockerfile:1
# Контекст сборки — корень репозитория:
#   docker build -f services/message-service/Dockerfile -t message-service .

# ---- build stage ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# 1. Копируем только файлы Gradle Wrapper
COPY gradlew ./
COPY gradle ./gradle

# 2. Скачиваем сам Gradle. Используем кэш, чтобы не качать его повторно.
# Этот слой будет кэшироваться Docker и перезапускаться только при изменении версии Gradle.
RUN --mount=type=cache,target=/root/.gradle \
    chmod +x gradlew && ./gradlew --version --no-daemon \

# 3. Копируем конфигурационные файлы проекта
COPY settings.gradle.kts build.gradle.kts ./
COPY build-logic ./build-logic
COPY libs ./libs

# 4. Копируем исходный код сервисов
COPY services ./services

# 5. Собираем проект.
# Используем тот же кэш для сохранения скачанных зависимостей (jar-файлов) между сборками.
#RUN chmod +x gradlew && ./gradlew --no-daemon :services:message-service:bootJar
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew --no-daemon :services:message-service:bootJar

# ---- runtime stage ----
FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
RUN useradd -r -u 1001 appuser
COPY --from=build /workspace/services/message-service/build/libs/*.jar app.jar
USER appuser
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

# CLAUDE.md

Конвенции проекта **messaging-platform** (Phase 1 — ядро доставки личных сообщений).
План фазы и контекст — в `docs/plans/` (каталог `docs/` гитигнорится, ведётся локально).

## Структура

Gradle multi-module monorepo, Kotlin DSL. Модули объявлены в `settings.gradle.kts`:

- `libs/common-web` — `@RestControllerAdvice`, модель `ApiError`, базовые DTO.
- `libs/common-security` — выпуск/валидация JWT, `JwtAuthenticationFilter`.
- `services/user-service` — PostgreSQL + Liquibase + JPA + S3(MinIO) + JWT.
- `services/connection-manager` — Redis-реестр `userId → instanceId`, online/offline.
- `services/chat-history-service` — MongoDB, хранение и выдача пропущенных сообщений.
- `services/message-service` — WebSocket + Kafka per-instance доставка (StatefulSet в k8s).

## Сборка и тесты

- `./gradlew build` — сборка всего; `./gradlew test` — полный набор тестов.
- JDK 21 (toolchain зафиксирован в `messaging.java-conventions`).
- Convention-плагины в `build-logic/src/main/kotlin/`:
  - `messaging.java-conventions` — Java 21, Lombok, `-parameters`, UTF-8.
  - `messaging.spring-conventions` — Spring Boot 3.3.x.
  - `messaging.testing-conventions` — JUnit 5 + Mockito + Testcontainers.
- Версии — только через version catalog `gradle/libs.versions.toml` (не хардкодить).
- **Testcontainers + Docker Engine 29+:** в testing-conventions выставлен
  `systemProperty("api.version", "1.44")` — без него docker-java падает с 400
  (min API 1.44). Не удалять.

## Паттерны кода

- **API-First.** У каждого сервиса свой `src/main/resources/openapi/*.yaml`.
  OpenAPI Generator (`generatorName = "spring"`, `interfaceOnly = true`) генерит
  интерфейсы и DTO в `build/generated/openapi`; `compileJava` зависит от
  `openApiGenerate`. Контроллеры реализуют сгенерированный интерфейс.
- **Сущности наружу не отдаём** — маппинг Entity ↔ DTO через MapStruct.
- Spring-бины: конструкторная инъекция, `@RequiredArgsConstructor` + `private final`.
- Spring Security — lambda DSL.
- Ошибки — единый `ApiError` из `common-web` через `@RestControllerAdvice`.

## Тестирование

- **Regular**: реализация и тесты в одной задаче; перед следующей задачей все тесты зелёные.
- Unit (`*Test.java`) — JUnit 5 + Mockito: сервисы, мапперы, утилиты.
- Integration (`*IT.java`) — Testcontainers: Postgres, Mongo, Redis, Kafka, MinIO.
- E2E ядра — `message-service` `PersonalMessageE2ETest` (cross-instance + offline).

## Архитектура доставки (вариант A)

Клиент → WS на инстанс N (`message-service`) → сохранение в `chat-history` →
lookup получателя в `connection-manager` (Redis) → publish в Kafka-топик инстанса
получателя (`ms-instance-<id>`) → инстанс-получатель читает свой топик и пушит в WS.
Offline → сообщение остаётся в `chat-history`, забирается через `getHomepage`.

> Внутренний транспорт между сервисами в MVP — **REST**. gRPC отложен в Phase 2.
> Группы/каналы, fan-out, API Gateway, Web App — Phase 2 (отдельный план).

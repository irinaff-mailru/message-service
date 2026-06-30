# CLAUDE.md

Конвенции проекта **messaging-platform** (Phase 1 — ядро личных сообщений; Phase 2 —
группы, каналы, шлюз, фронтенд, gRPC). Планы фаз и контекст — в `docs/plans/`
(каталог `docs/` гитигнорится, ведётся локально).

## Структура

Gradle multi-module monorepo, Kotlin DSL. Модули объявлены в `settings.gradle.kts`:

- `libs/common-web` — `@RestControllerAdvice`, модель `ApiError`, базовые DTO.
- `libs/common-security` — выпуск/валидация JWT, `JwtAuthenticationFilter`.
- `libs/grpc-contracts` — `.proto` и сгенерированные стабы внутренних вызовов.
- `libs/common-grpc` — общая обвязка gRPC-серверов/клиентов.
- `services/user-service` — PostgreSQL + Liquibase + JPA + S3(MinIO) + JWT.
- `services/connection-manager` — Redis-реестр `userId → instanceId`, online/offline.
- `services/chat-history-service` — MongoDB, хранение и выдача пропущенных сообщений, read-pointer каналов.
- `services/message-service` — WebSocket + Kafka per-instance доставка (StatefulSet в k8s); fan-out групп/каналов.
- `services/groups-channels-service` — группы, участники, каналы, подписчики. Два
  взаимозаменяемых хранилища за порт-абстракцией (`repository.*Store`): MongoDB
  (`repository.mongo`) и PostgreSQL/JPA+Liquibase (`repository.jpa`). Выбор —
  Spring-профилем `mongo` (по умолчанию) / `postgres` через `SPRING_PROFILES_ACTIVE`
  (в k8s — ключ `GC_PERSISTENCE_PROFILE` в `messaging-config`, без пересборки образа).
- `services/api-gateway` — Spring Cloud Gateway: маршрутизация, JWT, rate limiting, кэш.
- `services/web-app-service` — статичный фронтенд (login/home + WS-клиент).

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
- E2E — `message-service`: `PersonalMessageE2ETest` (личные, cross-instance + offline) и
  `GroupChannelE2ETest` (группы + каналы, online/offline + анти-fan-out хранения).

## Архитектура доставки (вариант A)

Клиент → WS на инстанс N (`message-service`) → сохранение в `chat-history` →
lookup получателя в `connection-manager` (Redis) → publish в Kafka-топик инстанса
получателя (`ms-instance-<id>`) → инстанс-получатель читает свой топик и пушит в WS.
Offline → сообщение остаётся в `chat-history`, забирается через `getHomepage`.

- **Группы (fan-out доставки):** состав из `groups-channels`; каждому участнику —
  копия с `group_id`, push онлайн-участникам, офлайн дозабирают через `getHomepage`.
- **Каналы (анти-fan-out хранения):** сообщение хранится **один раз** с `channel_id`;
  push только активным подписчикам, офлайн — по offset (read-pointer) через `getHomepage`.
- **API Gateway** — единая точка входа (JWT, rate limit, кэш, маршрутизация, WS-upgrade),
  без бизнес-логики.
- **Кеш `Directory` (Cache Aside + TTL):** состав групп и подписчики каналов из
  `groups-channels` кешируются в Redis по стратегии Cache Aside (`CachingDirectory`
  оборачивает REST/gRPC-делегат, `@Primary`). Каждая запись с обязательным TTL
  (`message.cache.directory.*`); инвалидация — по протуханию, без явного сброса.
  Ошибка Redis → мягкая деградация на делегат.

> Внутренний транспорт между сервисами — **gRPC** (профиль `grpc`; контракты в
> `libs/grpc-contracts`). REST-эндпоинты сохранены рядом — их использует Gateway и E2E.

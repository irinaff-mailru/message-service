# Messaging Platform (Phase 1)

Ядро доставки личных сообщений 1-на-1 в реальном времени по WebSocket: User Service,
Connection Manager, Message Service, Chat History Service. Подробности — в плане
`docs/plans/20260616-mvp-messaging-core.md`.

Стек: Java 21, Spring Boot 3.3.x, Gradle multi-module monorepo (Kotlin DSL, convention-плагины,
version catalog). Внутренний транспорт в MVP — REST (gRPC отложен в Phase 2).

## Сборка

```bash
./gradlew build
```

Требуется JDK 21 (toolchain зафиксирован в convention-плагинах).

## Локальный запуск инфраструктуры

Поднимаются PostgreSQL 17, MongoDB, Redis, Kafka (KRaft, без ZooKeeper) и MinIO (S3).

1. Подготовьте `.env` из шаблона (содержит креды, не коммитится):

   ```bash
   cp deploy/.env.example deploy/.env
   ```

2. Запуск:

   ```bash
   docker compose --env-file deploy/.env -f deploy/docker-compose.yml up -d
   ```

3. Проверка статуса (ждём `healthy` у всех сервисов):

   ```bash
   docker compose -f deploy/docker-compose.yml ps
   ```

4. Остановка (с сохранением данных):

   ```bash
   docker compose -f deploy/docker-compose.yml down
   ```

   Полная очистка вместе с томами:

   ```bash
   docker compose -f deploy/docker-compose.yml down -v
   ```

### Точки подключения (дефолтные порты)

| Сервис      | Хост (host)            | Внутри сети compose |
|-------------|------------------------|---------------------|
| PostgreSQL  | `localhost:5432`       | `postgres:5432`     |
| MongoDB     | `localhost:27017`      | `mongo:27017`       |
| Redis       | `localhost:6379`       | `redis:6379`        |
| Kafka       | `localhost:19092`      | `kafka:29092`       |
| MinIO API   | `localhost:9200`       | `minio:9000`        |
| MinIO консоль | `http://localhost:9201` | —                 |

> **Порты на Windows.** Стандартные `9000/9001` (MinIO) и `9092` (Kafka) попадают в
> зарезервированные системой диапазоны (`netsh interface ipv4 show excludedportrange protocol=tcp`),
> поэтому на хосте проброшены `9200/9201` и `19092`. Внутри сети compose порты обычные.

Креды берутся из `deploy/.env`. При старте автоматически создаётся MinIO-bucket под
аватары (по умолчанию `avatars`).

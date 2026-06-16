# Messaging Platform (Phase 1)

Ядро доставки личных сообщений 1-на-1 в реальном времени по WebSocket: User Service,
Connection Manager, Message Service, Chat History Service. Подробности — в плане
`docs/plans/20260616-mvp-messaging-core.md`.

Стек: Java 21, Spring Boot 3.3.x, Gradle multi-module monorepo (Kotlin DSL, convention-плагины,
version catalog). Внутренний транспорт в MVP — REST (gRPC отложен в Phase 2).

## Сервисы

| Модуль                         | Назначение                                                        | Хранилище     |
|--------------------------------|-------------------------------------------------------------------|---------------|
| `services/user-service`        | Регистрация, логин, поиск, JWT, аватар в S3                       | PostgreSQL, MinIO |
| `services/connection-manager`  | Реестр `userId → instanceId`, статус online/offline               | Redis         |
| `services/chat-history-service`| Хранение сообщений, выдача пропущенных (`getHomepage`)            | MongoDB       |
| `services/message-service`     | WebSocket, приём/доставка, Kafka per-instance маршрутизация       | Kafka         |
| `libs/common-web`              | `@RestControllerAdvice`, модель `ApiError`, базовые DTO           | —             |
| `libs/common-security`         | Выпуск/валидация JWT, `JwtAuthenticationFilter`                  | —             |

Конвенции и паттерны проекта — в [CLAUDE.md](CLAUDE.md).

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

## Образы

Multi-stage Dockerfile на каждый сервис (см. [deploy/build-images.md](deploy/build-images.md)).
Сборка из корня репозитория, теги — git sha / semver (без `latest` для кластера),
публикация в registry **Docker miniamd001**.

## Деплой в кластер (remote-miniamd001)

Манифесты — Kustomize: `deploy/k8s/base` (Namespace, ConfigMap, Secret-шаблон,
инфраструктура StatefulSet-ами с PVC, сервисы Deployment+Service+HPA+PDB,
message-service — StatefulSet со стабильными identity и per-instance Kafka-топиками)
и overlay `deploy/k8s/overlays/remote-miniamd001` (namespace, образы из registry
miniamd001, `imagePullSecrets`).

Локальная проверка манифестов (без кластера):

```bash
kubectl kustomize deploy/k8s/overlays/remote-miniamd001            # рендер
kubectl apply --dry-run=client -f <(kubectl kustomize deploy/k8s/overlays/remote-miniamd001)
```

Перед деплоем проставить реальные образ-теги и применить:

```bash
cd deploy/k8s/overlays/remote-miniamd001
kustomize edit set image \
  user-service=<registry>/miniamd001/user-service:<tag> \
  connection-manager=<registry>/miniamd001/connection-manager:<tag> \
  chat-history-service=<registry>/miniamd001/chat-history-service:<tag> \
  message-service=<registry>/miniamd001/message-service:<tag> \
  groups-channels-service=<registry>/miniamd001/groups-channels-service:<tag> \
  api-gateway=<registry>/miniamd001/api-gateway:<tag> \
  web-app-service=<registry>/miniamd001/web-app-service:<tag>

# server-side dry-run и применение (нужны kubeconfig и доступ к кластеру)
kubectl --kubeconfig config/config_miniamd001 --context miniamd001-context \
  apply -k . --dry-run=server
kubectl --kubeconfig config/config_miniamd001 --context miniamd001-context apply -k .
```

> Реальные секреты (`messaging-secret`) в кластере инжектятся через sealed-secrets/vault
> или `kubectl create secret`, а не из шаблона в репозитории.

## Архитектура (Phase 1)

Доставка личного сообщения: клиент → WS на инстанс N (Message Service) → сохранение в
Chat History → lookup получателя в Connection Manager (Redis) → publish в Kafka-топик
инстанса получателя (`ms-instance-<id>`) → инстанс-получатель читает свой топик и
пушит в WS-сокет. Offline: сообщение остаётся в Chat History, забирается через
`getHomepage` при возврате online.

> Внутренний транспорт между сервисами в MVP — REST. Переход на gRPC отложен в Phase 2.

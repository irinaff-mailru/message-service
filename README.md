# Messaging Platform

Платформа обмена сообщениями в реальном времени: личные чаты 1-на-1, группы и каналы.
Phase 1 — ядро доставки личных сообщений (`docs/plans/20260616-mvp-messaging-core.md`);
Phase 2 — группы, каналы, API Gateway, веб-фронтенд и внутренний транспорт на gRPC
(`docs/plans/20260616-phase2-groups-channels-gateway.md`).

Стек: Java 21, Spring Boot 3.3.x, Spring Cloud Gateway, gRPC, Gradle multi-module monorepo
(Kotlin DSL, convention-плагины, version catalog).

## Сервисы

| Модуль                          | Назначение                                                        | Хранилище     |
|---------------------------------|-------------------------------------------------------------------|---------------|
| `services/user-service`         | Регистрация, логин, поиск, JWT, аватар в S3                       | PostgreSQL, MinIO |
| `services/connection-manager`   | Реестр `userId → instanceId`, статус online/offline               | Redis         |
| `services/chat-history-service` | Хранение сообщений, выдача пропущенных (`getHomepage`), read-pointer каналов | MongoDB |
| `services/message-service`      | WebSocket, приём/доставка, Kafka per-instance маршрутизация, fan-out групп/каналов | Kafka |
| `services/groups-channels-service` | Группы, участники, каналы, подписчики                          | MongoDB       |
| `services/api-gateway`          | Единая точка входа: маршрутизация, JWT, rate limiting, кэш        | Redis         |
| `services/web-app-service`      | Статичный фронтенд (регистрация/логин/домашняя + WS-клиент)       | —             |
| `libs/common-web`               | `@RestControllerAdvice`, модель `ApiError`, базовые DTO           | —             |
| `libs/common-security`          | Выпуск/валидация JWT, `JwtAuthenticationFilter`                  | —             |
| `libs/grpc-contracts`           | `.proto` и сгенерированные стабы внутренних вызовов               | —             |
| `libs/common-grpc`              | Общая обвязка gRPC-серверов/клиентов                             | —             |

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

## Архитектура

Внешний трафик входит через **API Gateway** (Spring Cloud Gateway): JWT-валидация,
rate limiting (Redis), кэш GET-ответов, маршрутизация в сервисы и WS-upgrade на
Message Service. Бизнес-логики в шлюзе нет — только сквозная функциональность.

**Личное сообщение:** клиент → WS на инстанс N (Message Service) → сохранение в Chat
History → lookup получателя в Connection Manager (Redis) → publish в Kafka-топик инстанса
получателя (`ms-instance-<id>`) → инстанс-получатель читает свой топик и пушит в WS-сокет.
Offline: сообщение остаётся в Chat History, забирается через `getHomepage` при возврате online.

**Группа (fan-out доставки):** состав участников берётся из Groups & Channels; каждому
участнику (кроме отправителя) сохраняется копия с `group_id`, онлайн-участникам делается
push в Kafka-топик их инстанса, офлайн — только сохранение и дозабор через `getHomepage`.

**Канал (анти-fan-out хранения):** сообщение сохраняется в Chat History **один раз** с
`channel_id`; fan-out делается **только** для push-уведомлений активным (онлайн)
подписчикам через Kafka, при этом продвигается их read-pointer (offset). Офлайн-подписчики
дозабирают пропущенное по offset через `getHomepage`. За счёт этого канал масштабируется
без копий сообщения на каждого подписчика.

**Внутренний транспорт — gRPC.** Вызовы Message Service → Connection Manager / Chat
History / Groups & Channels идут по gRPC (профиль `grpc`); контракты — в `libs/grpc-contracts`,
общая обвязка — в `libs/common-grpc`. REST-эндпоинты сервисов сохранены рядом (их использует
Gateway и E2E-тесты), поэтому отдельная gRPC-трансляция на Gateway не требуется.

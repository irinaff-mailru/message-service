# Нагрузочное сравнение БД groups-channels-service (k6 + Prometheus + Grafana)

Сравниваем производительность одного и того же сервиса на двух хранилищах (MongoDB vs
PostgreSQL) для двух типичных read-сценариев. Переключение БД — профилем сервиса, без
пересборки. Метрики тегируются меткой `db` (mongo|postgres) — в Grafana два прогона видны
бок о бок.

## Что меряем

| Группа | Метрики |
|--------|---------|
| Latency сервера | `http_server_requests_seconds` (Micrometer): p50/p90/p95/p99 по `uri` |
| Latency клиента | k6 `http_req_duration` (p95/p99), `http_req_waiting` (TTFB) |
| Throughput | RPS: `rate(http_server_requests_seconds_count[…])`, k6 `http_reqs` |
| Ошибки | доля 5xx, k6 `http_req_failed` |
| Ресурсы | `process_cpu_usage`, `jvm_memory_used_bytes`, `jvm_gc_pause_seconds` |
| Пул Postgres | `hikaricp_connections_active/pending` (только postgres) |

## Сценарии

| Файл | Сценарий | Эндпоинты |
|------|----------|-----------|
| `gc-user-homepage.js` | «новые сообщения пользователя» (домашняя страница) | `GET /api/users/{id}/groups-channels` |
| `gc-user-search.js` | «поиск пользователя» (участники/подписчики) | `GET /api/groups/{id}/users`, `GET /api/channels/{id}/subscribers` |

Данные сидятся в `setup()` каждого прогона (через REST), поэтому ложатся именно в активную
БД. Размер сида настраивается: `SEED_USERS`, `SEED_GROUPS`, `SEED_GROUP_SIZE`,
`SEED_CHANNELS`, `SEED_CHANNEL_SUBS`.

**Нагрузка на заполненной («большой») базе:** сначала залейте данные через
[benchmark-seed](../benchmark-seed/REPORT.md), затем запускайте k6 с `REUSE_SEEDED=true` —
тогда `setup()` не сидит, а берёт id по соглашению об именах (`bench-group-N`/`bench-user-N`/
`bench-channel-N`) из того же пула (`SEED_USERS`/`SEED_GROUPS`/`SEED_CHANNELS`).

## Предварительно

- Установленный [k6](https://grafana.com/docs/k6/latest/set-up/install-k6/) на хосте.
- Docker (стенд из `deploy/docker-compose.yml`).
- Команды ниже — из корня репозитория. Переменные — в синтаксисе bash (Git Bash на Windows).

## Прогон A/B

### 1. Поднять стенд на MongoDB

```bash
GC_PROFILE=mongo docker compose --env-file deploy/.env -f deploy/docker-compose.yml up -d --build
```

Проверка готовности: http://localhost:8085/actuator/health → `UP`,
метрики: http://localhost:8085/actuator/prometheus,
Prometheus: http://localhost:9091, Grafana: http://localhost:3000 (admin/admin).

### 2. Прогнать оба сценария с меткой mongo

```bash
export LOAD_HOST=localhost:8085
export K6_PROMETHEUS_RW_SERVER_URL=http://localhost:9091/api/v1/write
export DB=mongo

k6 run -o experimental-prometheus-rw deploy/k6/gc-user-homepage.js
k6 run -o experimental-prometheus-rw deploy/k6/gc-user-search.js
```

### 3. Переключить сервис на PostgreSQL (без пересборки)

```bash
GC_PROFILE=postgres docker compose --env-file deploy/.env -f deploy/docker-compose.yml up -d groups-channels-service
```

Контейнер пересоздаётся, поднимается с профилем `postgres`; Liquibase создаёт схему в БД
`groups_channels` (БД создаётся init-скриптом Postgres при первом старте кластера).

### 4. Прогнать те же сценарии с меткой postgres

```bash
export DB=postgres
k6 run -o experimental-prometheus-rw deploy/k6/gc-user-homepage.js
k6 run -o experimental-prometheus-rw deploy/k6/gc-user-search.js
```

### 5. Сравнить в Grafana

Дашборд **groups-channels: DB benchmark (mongo vs postgres)** (provisioned, uid
`gc-db-benchmark`). Переменная `DB` сверху фильтрует хранилище; серии в легендах помечены
`mongo`/`postgres`, поэтому два прогона видны рядом.

| Ряд | Панели | Как читать |
|-----|--------|------------|
| Сервер (Micrometer) | Latency p95/p99 по endpoint, RPS, Error rate | основное сравнение: ниже p95/p99 и выше RPS при той же нагрузке — быстрее БД |
| Клиент (k6) | http_req_duration p99, RPS, http_req_failed, VUs | latency «снаружи» (с сетью), подтверждает серверную картину |
| Ресурсы | CPU, JVM heap, GC pause, HikariCP | объясняют разницу: насыщение пула (postgres), нагрузка GC/CPU |

> k6 по умолчанию пушит для trend-метрик только p99. Нужны другие перцентили клиента —
> задайте `K6_PROMETHEUS_RW_TREND_STATS="p(95),p(99)"` перед `k6 run`.

Сравнивать прогоны удобно по одинаковому окну времени (оба сценария на mongo, затем оба на
postgres) — выберите соответствующий интервал в правом верхнем углу Grafana.

## Остановка

```bash
docker compose -f deploy/docker-compose.yml down       # сохранить данные
docker compose -f deploy/docker-compose.yml down -v     # с удалением томов
```

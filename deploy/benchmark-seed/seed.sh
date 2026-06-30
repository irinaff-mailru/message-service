#!/usr/bin/env bash
# Заполнение БД groups-channels тестовыми данными для нагрузки на «большой» базе.
# Запуск из корня репозитория (нужны поднятые контейнеры postgres/mongo из docker-compose):
#   bash deploy/benchmark-seed/seed.sh                 # обе БД, ~10.2M связей (дефолт)
#   SEED_TARGET=postgres bash deploy/benchmark-seed/seed.sh
#   SEED_GROUPS=200000 SEED_CHANNELS=200000 bash deploy/benchmark-seed/seed.sh
set -euo pipefail

cd "$(dirname "$0")/../.."   # → корень репозитория
COMPOSE=(docker compose -f deploy/docker-compose.yml)

USERS=${SEED_USERS:-1000000}
GROUPS=${SEED_GROUPS:-100000}
GSIZE=${SEED_GROUP_SIZE:-50}
CHANNELS=${SEED_CHANNELS:-100000}
CSUBS=${SEED_CHANNEL_SUBS:-50}
TARGET=${SEED_TARGET:-both}             # postgres | mongo | both
USER_INDEX=${SEED_USER_INDEX:-true}

PG_DB=${POSTGRES_GC_DB:-groups_channels}
PG_USER=${POSTGRES_USER:-app}
MONGO_USER=${MONGO_INITDB_ROOT_USERNAME:-app}
MONGO_PASS=${MONGO_INITDB_ROOT_PASSWORD:-app_secret}

total=$(( GROUPS * GSIZE + CHANNELS * CSUBS ))
echo ">> сид: users=$USERS groups=${GROUPS}x${GSIZE} channels=${CHANNELS}x${CSUBS} target=$TARGET"
echo ">> ожидается строк-связей: ~$total (+ метаданные групп/каналов)"

seed_postgres() {
  echo ">> PostgreSQL ($PG_DB)…"
  "${COMPOSE[@]}" exec -T postgres psql -v ON_ERROR_STOP=1 -U "$PG_USER" -d "$PG_DB" \
    -v groups="$GROUPS" -v gsize="$GSIZE" -v channels="$CHANNELS" -v csubs="$CSUBS" -v users="$USERS" \
    < deploy/benchmark-seed/seed-postgres.sql
}

seed_mongo() {
  echo ">> MongoDB (groups_channels)…"
  local vars="var USERS=$USERS,GROUPS=$GROUPS,GSIZE=$GSIZE,CHANNELS=$CHANNELS,CSUBS=$CSUBS,USER_INDEX=$USER_INDEX;"
  { echo "$vars"; cat deploy/benchmark-seed/seed-mongo.js; } | \
    "${COMPOSE[@]}" exec -T mongo mongosh --quiet \
      "mongodb://$MONGO_USER:$MONGO_PASS@localhost:27017/groups_channels?authSource=admin"
}

case "$TARGET" in
  postgres) seed_postgres ;;
  mongo)    seed_mongo ;;
  both)     seed_postgres; seed_mongo ;;
  *) echo "SEED_TARGET должен быть postgres|mongo|both" >&2; exit 1 ;;
esac

echo ">> готово."

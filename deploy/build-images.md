# Сборка и публикация образов

Образы собираются из **корня репозитория** (multi-stage: сборка bootJar в JDK-21,
рантайм в JRE-21, запуск под непривилегированным пользователем). Для кластера
теги пинятся к git sha / semver — `latest` намеренно не используем.

## Сервисы и порты

| Сервис                 | Dockerfile                                  | Порт |
|------------------------|---------------------------------------------|------|
| user-service           | `services/user-service/Dockerfile`          | 8081 |
| connection-manager     | `services/connection-manager/Dockerfile`    | 8082 |
| chat-history-service   | `services/chat-history-service/Dockerfile`  | 8083 |
| message-service        | `services/message-service/Dockerfile`       | 8084 |
| groups-channels-service| `services/groups-channels-service/Dockerfile`| 8085 |
| api-gateway            | `services/api-gateway/Dockerfile`           | 8080 |
| web-app-service        | `services/web-app-service/Dockerfile`       | 8086 |

## Локальная сборка

```bash
# из корня репозитория (контекст = .)
docker build -f services/user-service/Dockerfile         -t user-service:dev .
docker build -f services/connection-manager/Dockerfile   -t connection-manager:dev .
docker build -f services/chat-history-service/Dockerfile -t chat-history-service:dev .
docker build -f services/message-service/Dockerfile      -t message-service:dev .
docker build -f services/groups-channels-service/Dockerfile -t groups-channels-service:dev .
docker build -f services/api-gateway/Dockerfile          -t api-gateway:dev .
docker build -f services/web-app-service/Dockerfile      -t web-app-service:dev .
```

## Тегирование (git sha / semver, без latest)

```bash
REGISTRY=<registry-host>/miniamd001      # registry Docker miniamd001
TAG=$(git rev-parse --short HEAD)         # или semver, напр. 1.0.0

for s in user-service connection-manager chat-history-service message-service groups-channels-service api-gateway web-app-service; do
  docker build -f services/$s/Dockerfile -t $REGISTRY/$s:$TAG .
done
```

## Публикация в registry Docker miniamd001

```bash
docker login <registry-host>             # креды registry miniamd001
for s in user-service connection-manager chat-history-service message-service groups-channels-service api-gateway web-app-service; do
  docker push $REGISTRY/$s:$TAG
done
```

В кластере доступ к приватному registry — через `imagePullSecrets`:

```bash
kubectl --kubeconfig config/config_miniamd001 --context miniamd001-context \
  -n messaging create secret docker-registry miniamd001-registry \
  --docker-server=<registry-host> \
  --docker-username=<user> --docker-password=<password>
```

Секрет подключается в Deployment/StatefulSet через `spec.template.spec.imagePullSecrets`
(см. Kustomize overlay `deploy/k8s/overlays/remote-miniamd001`).

## Локальная проверка собранных образов

Образы сервисов запускаются поверх инфраструктуры из `deploy/docker-compose.yml`
(Postgres/Mongo/Redis/Kafka/MinIO). Сервису передаются адреса зависимостей **внутри
сети compose** (`postgres:5432`, `mongo:27017`, `redis:6379`, `kafka:29092`,
`minio:9000`) через env. Health-проба — `GET /actuator/health` на порту сервиса.

Пример запуска user-service против поднятой инфраструктуры:

```bash
docker run --rm --network messaging-platform_default \
  -e DB_URL=jdbc:postgresql://postgres:5432/users \
  -e DB_USERNAME=app -e DB_PASSWORD=app_secret \
  -e S3_ENDPOINT=http://minio:9000 -e S3_PUBLIC_URL=http://localhost:9200 \
  -p 8081:8081 user-service:dev

# healthcheck
curl -fsS http://localhost:8081/actuator/health   # -> {"status":"UP"}
```

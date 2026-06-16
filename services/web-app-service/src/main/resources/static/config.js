// Базовые адреса. По умолчанию всё ходит через API Gateway.
// Переопределяются при необходимости (например, инъекцией на этапе деплоя).
window.APP_CONFIG = {
    // HTTP API через Gateway.
    gatewayBaseUrl: window.GATEWAY_BASE_URL || "http://localhost:8080",
    // WebSocket через Gateway (тот же хост, схема ws/wss).
    wsBaseUrl: window.WS_BASE_URL || "ws://localhost:8080"
};

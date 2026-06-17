// Базовые адреса. Gateway — единая точка входа: страница и API на одном origin.
// По умолчанию берём origin текущей страницы (работает с любого хоста/порта и
// без CORS), при необходимости переопределяется window.GATEWAY_BASE_URL / WS_BASE_URL.
(function () {
    var origin = window.location.origin;            // http(s)://host:port
    var wsOrigin = origin.replace(/^http/i, "ws");  // -> ws(s)://host:port
    window.APP_CONFIG = {
        // HTTP API через Gateway (тот же origin, что и страница).
        gatewayBaseUrl: window.GATEWAY_BASE_URL || origin,
        // WebSocket через Gateway (тот же хост, схема ws/wss).
        wsBaseUrl: window.WS_BASE_URL || wsOrigin
    };
})();

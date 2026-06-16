package com.messaging.common.grpc;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Конфигурация встроенного gRPC-сервера.
 *
 * @param port    порт сервера (0 — эфемерный, удобно для тестов)
 * @param enabled запускать ли сервер (по умолчанию true)
 */
@ConfigurationProperties(prefix = "grpc.server")
public record GrpcServerProperties(Integer port, Boolean enabled) {

    public int portOrDefault() {
        return port == null ? 9090 : port;
    }

    public boolean enabledOrDefault() {
        return enabled == null || enabled;
    }
}

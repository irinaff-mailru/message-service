package com.messaging.ms.client;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param baseUrl базовый URL Connection Manager, например http://localhost:8082
 */
@ConfigurationProperties(prefix = "connection-manager")
public record ConnectionManagerClientProperties(String baseUrl) {
}

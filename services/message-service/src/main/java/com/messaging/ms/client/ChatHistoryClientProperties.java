package com.messaging.ms.client;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param baseUrl базовый URL Chat History Service, например http://localhost:8083
 */
@ConfigurationProperties(prefix = "chat-history")
public record ChatHistoryClientProperties(String baseUrl) {
}

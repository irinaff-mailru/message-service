package com.messaging.chat.client;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param baseUrl базовый URL Groups &amp; Channels Service, например http://localhost:8085
 */
@ConfigurationProperties(prefix = "groups-channels")
public record GroupsChannelsClientProperties(String baseUrl) {
}

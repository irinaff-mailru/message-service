package com.messaging.ms.client.grpc;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Адреса gRPC-серверов внутренних сервисов (формат {@code host:port}).
 *
 * @param connectionManager Connection Manager
 * @param chatHistory       Chat History
 * @param groupsChannels    Groups &amp; Channels
 */
@ConfigurationProperties(prefix = "grpc.client")
public record GrpcClientProperties(String connectionManager, String chatHistory, String groupsChannels) {
}

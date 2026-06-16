package com.messaging.connection.service;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Параметры реестра соединений.
 *
 * @param ttl время жизни записи userId -> instanceId; обновляется при повторной
 *            регистрации (heartbeat). По истечении запись считается offline.
 */
@ConfigurationProperties(prefix = "connection.registry")
public record ConnectionRegistryProperties(Duration ttl) {
}

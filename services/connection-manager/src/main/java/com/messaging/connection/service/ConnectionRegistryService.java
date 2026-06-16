package com.messaging.connection.service;

import java.util.Optional;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Реестр соединений поверх Redis: ключ {@code conn:{userId}} -> {@code instanceId} с TTL.
 * TTL играет роль heartbeat-протухания: пропавший без unregister клиент со временем
 * автоматически становится offline.
 */
@Service
@RequiredArgsConstructor
public class ConnectionRegistryService {

    private static final String KEY_PREFIX = "conn:";

    private final StringRedisTemplate redisTemplate;
    private final ConnectionRegistryProperties properties;

    public void register(String userId, String instanceId) {
        redisTemplate.opsForValue().set(key(userId), instanceId, properties.ttl());
    }

    public void unregister(String userId) {
        redisTemplate.delete(key(userId));
    }

    /** @return instanceId, если пользователь онлайн */
    public Optional<String> lookup(String userId) {
        return Optional.ofNullable(redisTemplate.opsForValue().get(key(userId)));
    }

    public boolean isOnline(String userId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key(userId)));
    }

    private static String key(String userId) {
        return KEY_PREFIX + userId;
    }
}

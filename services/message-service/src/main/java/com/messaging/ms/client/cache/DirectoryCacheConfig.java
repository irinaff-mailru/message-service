package com.messaging.ms.client.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.messaging.ms.client.Directory;
import com.messaging.ms.client.GroupsChannelsClient;
import com.messaging.ms.config.DirectoryCacheProperties;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * Проводка кеширующего {@link Directory}. Сервисы инжектят {@code Directory} без квалификатора
 * и получают {@link CachingDirectory} ({@link Primary}); он оборачивает делегат с именем
 * {@code directoryDelegate} — REST вне профиля {@code grpc} (см. ниже) либо gRPC внутри него
 * (см. {@code GrpcClientsConfig}). Двух {@link Primary}-бинов одного типа быть не должно.
 */
@Configuration
public class DirectoryCacheConfig {

    /** Делегат вне профиля {@code grpc} — REST-клиент Groups &amp; Channels. */
    @Bean
    @Profile("!grpc")
    public Directory directoryDelegate(GroupsChannelsClient groupsChannelsClient) {
        return groupsChannelsClient;
    }

    @Bean
    @Primary
    public Directory cachingDirectory(@Qualifier("directoryDelegate") Directory delegate,
                                      StringRedisTemplate redisTemplate,
                                      ObjectMapper objectMapper,
                                      DirectoryCacheProperties properties) {
        return new CachingDirectory(delegate, redisTemplate, objectMapper, properties);
    }
}

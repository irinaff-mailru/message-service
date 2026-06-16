package com.messaging.chat.config;

import com.messaging.chat.client.GroupsChannelsClientProperties;
import com.messaging.common.web.GlobalExceptionHandler;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching
@EnableConfigurationProperties(GroupsChannelsClientProperties.class)
public class ChatHistoryConfig {

    /** common-web лежит вне base-пакета сканирования — регистрируем advice явно. */
    @Bean
    public GlobalExceptionHandler globalExceptionHandler() {
        return new GlobalExceptionHandler();
    }

    /** Кэш частых запросов истории канала; инвалидируется при публикации в канал. */
    @Bean
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager("channelHistory");
    }
}

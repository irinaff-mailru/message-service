package com.messaging.ms.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * TTL кеша Cache Aside для данных Groups &amp; Channels. TTL обязателен для каждой записи:
 * по нему изменения членства/подписок подхватываются без явной инвалидации.
 *
 * @param groupUsersTtl           время жизни кеша состава группы
 * @param channelSubscribersTtl   время жизни кеша подписчиков канала
 */
@ConfigurationProperties(prefix = "message.cache.directory")
public record DirectoryCacheProperties(Duration groupUsersTtl, Duration channelSubscribersTtl) {
}

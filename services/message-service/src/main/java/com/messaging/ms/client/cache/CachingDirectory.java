package com.messaging.ms.client.cache;

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.messaging.ms.client.Directory;
import com.messaging.ms.config.DirectoryCacheProperties;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * Cache Aside поверх Redis для часто запрашиваемых данных Groups &amp; Channels
 * (состав групп, подписчики каналов). Читаем из кеша; промах — идём в делегат и кладём
 * результат в Redis <b>с обязательным TTL</b>. Записи в Groups &amp; Channels кеш не трогает —
 * консистентность обеспечивает TTL (изменения подхватываются не позже его истечения).
 *
 * <p>Кеш не источник правды: любые ошибки Redis логируются и приводят к мягкой деградации —
 * прозрачному fallback на делегат.
 */
@Slf4j
public class CachingDirectory implements Directory {

    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {
    };

    private final Directory delegate;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final DirectoryCacheProperties properties;

    public CachingDirectory(Directory delegate,
                            StringRedisTemplate redisTemplate,
                            ObjectMapper objectMapper,
                            DirectoryCacheProperties properties) {
        this.delegate = delegate;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Override
    public List<String> getGroupUsers(String groupId) {
        return cached(groupUsersKey(groupId), properties.groupUsersTtl(), () -> delegate.getGroupUsers(groupId));
    }

    @Override
    public List<String> getChannelSubscribers(String channelId) {
        return cached(channelSubscribersKey(channelId), properties.channelSubscribersTtl(),
                () -> delegate.getChannelSubscribers(channelId));
    }

    /** Cache Aside: hit → из Redis; miss → loader + запись с TTL; ошибка Redis → loader. */
    private List<String> cached(String key, Duration ttl, Supplier<List<String>> loader) {
        List<String> cachedValue = readCache(key);
        if (cachedValue != null) {
            return cachedValue;
        }
        List<String> value = loader.get();
        writeCache(key, value, ttl);
        return value;
    }

    private List<String> readCache(String key) {
        try {
            String json = redisTemplate.opsForValue().get(key);
            return json == null ? null : objectMapper.readValue(json, STRING_LIST);
        } catch (Exception e) {
            log.warn("Cache read failed for key {}, falling back to delegate: {}", key, e.toString());
            return null;
        }
    }

    private void writeCache(String key, List<String> value, Duration ttl) {
        try {
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(value), ttl);
        } catch (Exception e) {
            log.warn("Cache write failed for key {}: {}", key, e.toString());
        }
    }

    private static String groupUsersKey(String groupId) {
        return "gc:group:" + groupId + ":users";
    }

    private static String channelSubscribersKey(String channelId) {
        return "gc:channel:" + channelId + ":subscribers";
    }
}

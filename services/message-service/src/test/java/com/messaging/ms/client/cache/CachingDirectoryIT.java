package com.messaging.ms.client.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.messaging.ms.client.Directory;
import com.messaging.ms.config.DirectoryCacheProperties;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * Cache Aside против реального Redis: промах ходит в делегат и кладёт значение с TTL,
 * повторный вызов отдаётся из кеша без обращения к делегату.
 */
@Testcontainers
class CachingDirectoryIT {

    private static final Duration GROUP_TTL = Duration.ofMinutes(5);
    private static final Duration CHANNEL_TTL = Duration.ofMinutes(2);

    @Container
    static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7"))
            .withExposedPorts(6379);

    private LettuceConnectionFactory connectionFactory;
    private StringRedisTemplate redisTemplate;
    private Directory delegate;
    private CachingDirectory cache;

    @BeforeEach
    void setUp() {
        connectionFactory = new LettuceConnectionFactory(redis.getHost(), redis.getMappedPort(6379));
        connectionFactory.afterPropertiesSet();
        redisTemplate = new StringRedisTemplate(connectionFactory);
        redisTemplate.afterPropertiesSet();

        delegate = mock(Directory.class);
        cache = new CachingDirectory(delegate, redisTemplate, new ObjectMapper(),
                new DirectoryCacheProperties(GROUP_TTL, CHANNEL_TTL));
    }

    @AfterEach
    void tearDown() {
        redisTemplate.delete(List.of("gc:group:g1:users", "gc:channel:c1:subscribers"));
        connectionFactory.destroy();
    }

    @Test
    void missLoadsDelegateAndStoresWithTtlThenHitsCache() {
        when(delegate.getGroupUsers("g1")).thenReturn(List.of("alice", "bob"));

        List<String> first = cache.getGroupUsers("g1");   // miss → делегат + запись
        List<String> second = cache.getGroupUsers("g1");  // hit → из Redis

        assertThat(first).containsExactly("alice", "bob");
        assertThat(second).containsExactly("alice", "bob");
        // делегат вызван ровно один раз — второй запрос обслужен кешем
        verify(delegate, times(1)).getGroupUsers("g1");

        // TTL обязателен и положителен, в пределах настроенного времени жизни группы
        Long ttlSeconds = redisTemplate.getExpire("gc:group:g1:users");
        assertThat(ttlSeconds).isNotNull().isPositive().isLessThanOrEqualTo(GROUP_TTL.toSeconds());
    }

    @Test
    void channelSubscribersStoredWithChannelTtl() {
        when(delegate.getChannelSubscribers("c1")).thenReturn(List.of("sub-1"));

        cache.getChannelSubscribers("c1");

        Long ttlSeconds = redisTemplate.getExpire("gc:channel:c1:subscribers");
        assertThat(ttlSeconds).isNotNull().isPositive().isLessThanOrEqualTo(CHANNEL_TTL.toSeconds());
    }
}

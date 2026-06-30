package com.messaging.ms.client.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.messaging.ms.client.Directory;
import com.messaging.ms.config.DirectoryCacheProperties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class CachingDirectoryTest {

    private static final Duration GROUP_TTL = Duration.ofMinutes(5);
    private static final Duration CHANNEL_TTL = Duration.ofMinutes(2);

    @Mock
    private Directory delegate;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOps;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private CachingDirectory cache;

    @BeforeEach
    void setUp() {
        cache = new CachingDirectory(delegate, redisTemplate, objectMapper,
                new DirectoryCacheProperties(GROUP_TTL, CHANNEL_TTL));
    }

    @Test
    void missLoadsFromDelegateAndStoresWithTtl() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("gc:group:g1:users")).thenReturn(null);
        when(delegate.getGroupUsers("g1")).thenReturn(List.of("alice", "bob"));

        List<String> result = cache.getGroupUsers("g1");

        assertThat(result).containsExactly("alice", "bob");
        verify(delegate).getGroupUsers("g1");
        // TTL обязателен: запись кладётся с временем жизни группы.
        verify(valueOps).set("gc:group:g1:users", "[\"alice\",\"bob\"]", GROUP_TTL);
    }

    @Test
    void hitReturnsFromCacheWithoutCallingDelegate() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("gc:channel:c1:subscribers")).thenReturn("[\"x\",\"y\"]");

        List<String> result = cache.getChannelSubscribers("c1");

        assertThat(result).containsExactly("x", "y");
        verify(delegate, never()).getChannelSubscribers(anyString());
    }

    @Test
    void channelMissUsesChannelTtl() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("gc:channel:c1:subscribers")).thenReturn(null);
        when(delegate.getChannelSubscribers("c1")).thenReturn(List.of("sub"));

        cache.getChannelSubscribers("c1");

        verify(valueOps).set(eq("gc:channel:c1:subscribers"), anyString(), eq(CHANNEL_TTL));
    }

    @Test
    void redisFailureFallsBackToDelegate() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get(anyString())).thenThrow(new RuntimeException("redis down"));
        when(delegate.getGroupUsers("g1")).thenReturn(List.of("alice"));

        List<String> result = cache.getGroupUsers("g1");

        assertThat(result).containsExactly("alice");
        verify(delegate).getGroupUsers("g1");
    }
}

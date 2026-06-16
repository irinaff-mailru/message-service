package com.messaging.connection.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest
@Testcontainers
class ConnectionRegistryServiceIT {

    @Container
    static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    }

    @Autowired
    private ConnectionRegistryService service;

    @Test
    void registersLooksUpAndUnregisters() {
        service.register("user-1", "ms-instance-a");

        assertThat(service.isOnline("user-1")).isTrue();
        assertThat(service.lookup("user-1")).contains("ms-instance-a");

        service.unregister("user-1");

        assertThat(service.isOnline("user-1")).isFalse();
        assertThat(service.lookup("user-1")).isEmpty();
    }

    @Test
    void reportsOfflineForUnknownUser() {
        assertThat(service.isOnline("ghost")).isFalse();
        assertThat(service.lookup("ghost")).isEmpty();
    }

    @Test
    void reregistrationMovesUserToNewInstance() {
        service.register("user-2", "ms-instance-a");
        service.register("user-2", "ms-instance-b");

        assertThat(service.lookup("user-2")).contains("ms-instance-b");
    }
}

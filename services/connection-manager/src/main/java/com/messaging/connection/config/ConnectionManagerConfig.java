package com.messaging.connection.config;

import com.messaging.common.web.GlobalExceptionHandler;
import com.messaging.connection.service.ConnectionRegistryProperties;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ConnectionRegistryProperties.class)
public class ConnectionManagerConfig {

    /** common-web лежит вне base-пакета сканирования — регистрируем advice явно. */
    @Bean
    public GlobalExceptionHandler globalExceptionHandler() {
        return new GlobalExceptionHandler();
    }
}

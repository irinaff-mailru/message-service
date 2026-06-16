package com.messaging.gateway.config;

import com.messaging.common.security.JwtProperties;
import com.messaging.common.security.JwtService;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Безопасность Gateway: JWT валидируется на входе сквозным фильтром
 * {@link com.messaging.gateway.filter.JwtAuthGatewayFilter} (без бизнес-логики).
 */
@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    @Bean
    public JwtService jwtService(JwtProperties properties) {
        return new JwtService(properties);
    }
}

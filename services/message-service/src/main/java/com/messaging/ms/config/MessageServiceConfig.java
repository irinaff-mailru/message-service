package com.messaging.ms.config;

import com.messaging.common.security.JwtProperties;
import com.messaging.common.security.JwtService;
import com.messaging.ms.client.ChatHistoryClientProperties;
import com.messaging.ms.client.ConnectionManagerClientProperties;
import com.messaging.ms.client.GroupsChannelsClientProperties;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({
        JwtProperties.class,
        ConnectionManagerClientProperties.class,
        ChatHistoryClientProperties.class,
        GroupsChannelsClientProperties.class,
        DirectoryCacheProperties.class
})
public class MessageServiceConfig {

    @Bean
    public JwtService jwtService(JwtProperties properties) {
        return new JwtService(properties);
    }
}

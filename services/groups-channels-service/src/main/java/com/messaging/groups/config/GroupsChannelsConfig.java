package com.messaging.groups.config;

import com.messaging.common.web.GlobalExceptionHandler;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GroupsChannelsConfig {

    /** common-web лежит вне base-пакета сканирования — регистрируем advice явно. */
    @Bean
    public GlobalExceptionHandler globalExceptionHandler() {
        return new GlobalExceptionHandler();
    }
}

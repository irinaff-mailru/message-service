package com.messaging.common.grpc;

import java.util.List;

import io.grpc.BindableService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Авто-конфигурация встроенного gRPC-сервера: подхватывается любым сервисом, который
 * зависит от {@code common-grpc} и объявляет {@link BindableService}-бины.
 */
@AutoConfiguration
@EnableConfigurationProperties(GrpcServerProperties.class)
@ConditionalOnProperty(prefix = "grpc.server", name = "enabled", havingValue = "true", matchIfMissing = true)
public class GrpcServerAutoConfiguration {

    @Bean
    public GrpcServerRunner grpcServerRunner(GrpcServerProperties properties, List<BindableService> services) {
        return new GrpcServerRunner(properties, services);
    }
}

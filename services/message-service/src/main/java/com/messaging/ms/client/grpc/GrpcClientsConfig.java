package com.messaging.ms.client.grpc;

import com.messaging.ms.client.Directory;
import com.messaging.ms.client.MessageStore;
import com.messaging.ms.client.PeerLookup;

import io.grpc.Grpc;
import io.grpc.InsecureChannelCredentials;
import io.grpc.ManagedChannel;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;

/**
 * Активирует gRPC-транспорт для внутренних вызовов Message Service (профиль {@code grpc}).
 * gRPC-бины помечены {@link Primary}: вытесняют REST-реализации, при этом REST-клиенты
 * остаются в контексте (например, {@code ConnectionManagerClient} нужен WS-хендлеру
 * для register/unregister).
 */
@Configuration
@Profile("grpc")
@EnableConfigurationProperties(GrpcClientProperties.class)
public class GrpcClientsConfig {

    @Bean(destroyMethod = "shutdownNow")
    public ManagedChannel connectionManagerChannel(GrpcClientProperties properties) {
        return channel(properties.connectionManager());
    }

    @Bean(destroyMethod = "shutdownNow")
    public ManagedChannel chatHistoryChannel(GrpcClientProperties properties) {
        return channel(properties.chatHistory());
    }

    @Bean(destroyMethod = "shutdownNow")
    public ManagedChannel groupsChannelsChannel(GrpcClientProperties properties) {
        return channel(properties.groupsChannels());
    }

    @Bean
    @Primary
    public PeerLookup grpcPeerLookup(ManagedChannel connectionManagerChannel) {
        return new GrpcPeerLookup(connectionManagerChannel);
    }

    @Bean
    @Primary
    public MessageStore grpcMessageStore(ManagedChannel chatHistoryChannel) {
        return new GrpcMessageStore(chatHistoryChannel);
    }

    /**
     * gRPC-делегат Groups &amp; Channels (имя {@code directoryDelegate}). Не {@link Primary}:
     * наружу сервисам отдаётся кеширующий {@code cachingDirectory}, который оборачивает этот бин.
     */
    @Bean
    public Directory directoryDelegate(ManagedChannel groupsChannelsChannel) {
        return new GrpcDirectory(groupsChannelsChannel);
    }

    private ManagedChannel channel(String target) {
        return Grpc.newChannelBuilder(target, InsecureChannelCredentials.create()).build();
    }
}

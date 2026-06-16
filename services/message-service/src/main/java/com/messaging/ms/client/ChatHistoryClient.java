package com.messaging.ms.client;

import java.util.Map;

import com.messaging.ms.kafka.MessageEnvelope;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** REST-клиент к Chat History Service (сохранение сообщений). */
@Component
public class ChatHistoryClient {

    private final RestClient restClient;

    public ChatHistoryClient(RestClient.Builder builder, ChatHistoryClientProperties properties) {
        this.restClient = builder.baseUrl(properties.baseUrl()).build();
    }

    /** Сохраняет личное сообщение и возвращает его с присвоенными messageId и timestamp. */
    public MessageEnvelope store(String senderId, String recipientId, String text) {
        return restClient.post()
                .uri("/api/chat/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("senderId", senderId, "recipientId", recipientId, "text", text))
                .retrieve()
                .body(MessageEnvelope.class);
    }

    /** Сохраняет копию группового сообщения для получателя (несёт groupId). */
    public MessageEnvelope storeGroupMessage(String senderId, String recipientId, String groupId, String text) {
        return restClient.post()
                .uri("/api/chat/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("senderId", senderId, "recipientId", recipientId, "groupId", groupId, "text", text))
                .retrieve()
                .body(MessageEnvelope.class);
    }
}

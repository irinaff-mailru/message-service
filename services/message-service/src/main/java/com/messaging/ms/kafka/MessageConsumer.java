package com.messaging.ms.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.messaging.ms.ws.SocketRegistry;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

/**
 * Читает топик своего инстанса ({@code ms-instance-<id>}) и пушит сообщение в
 * локальную WS-сессию получателя. Если сессии нет или она закрыта (получатель
 * отвалился) — сообщение остаётся в Chat History как недоставленное.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MessageConsumer {

    private final SocketRegistry socketRegistry;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "#{@instanceIdProvider.topic()}",
            groupId = "#{@instanceIdProvider.instanceId()}")
    public void onMessage(MessageEnvelope envelope) {
        socketRegistry.get(envelope.recipientId())
                .ifPresentOrElse(
                        session -> push(session, envelope),
                        () -> log.debug("No local session for recipient {}, message {} stays undelivered",
                                envelope.recipientId(), envelope.messageId()));
    }

    private void push(WebSocketSession session, MessageEnvelope envelope) {
        if (!session.isOpen()) {
            log.debug("Session for {} already closed, skip push of {}",
                    envelope.recipientId(), envelope.messageId());
            return;
        }
        try {
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(envelope)));
        } catch (Exception ex) {
            log.warn("Failed to push message {} to recipient {}",
                    envelope.messageId(), envelope.recipientId(), ex);
        }
    }
}

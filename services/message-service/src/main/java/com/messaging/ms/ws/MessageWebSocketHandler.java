package com.messaging.ms.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.messaging.ms.client.ConnectionManagerClient;
import com.messaging.ms.config.InstanceIdProvider;
import com.messaging.ms.service.InvalidMessageException;
import com.messaging.ms.service.MessageSendService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.stereotype.Component;

/**
 * Обрабатывает жизненный цикл WS-сессии: на connect регистрирует пользователя в
 * Connection Manager (userId -> instanceId), на disconnect снимает регистрацию.
 * Входящие сообщения отправляются через {@link MessageSendService}.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MessageWebSocketHandler extends TextWebSocketHandler {

    private final ConnectionManagerClient connectionManagerClient;
    private final InstanceIdProvider instanceIdProvider;
    private final MessageSendService messageSendService;
    private final SocketRegistry socketRegistry;
    private final ObjectMapper objectMapper;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String userId = userId(session);
        socketRegistry.add(userId, session);
        connectionManagerClient.register(userId, instanceIdProvider.instanceId());
        log.debug("WS connected: userId={} instance={}", userId, instanceIdProvider.instanceId());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String userId = userId(session);
        if (userId != null) {
            socketRegistry.remove(userId);
            connectionManagerClient.unregister(userId);
            log.debug("WS closed: userId={} status={}", userId, status);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String senderId = userId(session);
        IncomingMessage incoming;
        try {
            incoming = objectMapper.readValue(message.getPayload(), IncomingMessage.class);
        } catch (Exception ex) {
            session.sendMessage(new TextMessage("{\"error\":\"malformed message\"}"));
            return;
        }
        try {
            messageSendService.send(senderId, incoming.recipientId(), incoming.text());
        } catch (InvalidMessageException ex) {
            session.sendMessage(new TextMessage("{\"error\":\"" + ex.getMessage() + "\"}"));
        }
    }

    private static String userId(WebSocketSession session) {
        return (String) session.getAttributes().get(JwtHandshakeInterceptor.USER_ID_ATTRIBUTE);
    }
}

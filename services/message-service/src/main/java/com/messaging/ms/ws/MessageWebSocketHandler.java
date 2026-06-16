package com.messaging.ms.ws;

import com.messaging.ms.client.ConnectionManagerClient;
import com.messaging.ms.config.InstanceIdProvider;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.stereotype.Component;

/**
 * Обрабатывает жизненный цикл WS-сессии: на connect регистрирует пользователя в
 * Connection Manager (userId -> instanceId), на disconnect снимает регистрацию.
 * Приём сообщений ({@code handleTextMessage}) реализуется в Task 12.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MessageWebSocketHandler extends TextWebSocketHandler {

    private final ConnectionManagerClient connectionManagerClient;
    private final InstanceIdProvider instanceIdProvider;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String userId = userId(session);
        connectionManagerClient.register(userId, instanceIdProvider.instanceId());
        log.debug("WS connected: userId={} instance={}", userId, instanceIdProvider.instanceId());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String userId = userId(session);
        if (userId != null) {
            connectionManagerClient.unregister(userId);
            log.debug("WS closed: userId={} status={}", userId, status);
        }
    }

    private static String userId(WebSocketSession session) {
        return (String) session.getAttributes().get(JwtHandshakeInterceptor.USER_ID_ATTRIBUTE);
    }
}

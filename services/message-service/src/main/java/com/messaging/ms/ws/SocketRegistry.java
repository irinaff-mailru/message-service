package com.messaging.ms.ws;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

/**
 * Локальный реестр активных WS-сессий ЭТОГО инстанса: {@code userId -> session}.
 * Используется consumer-ом для поиска сокета получателя.
 */
@Component
public class SocketRegistry {

    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();

    public void add(String userId, WebSocketSession session) {
        sessions.put(userId, session);
    }

    public void remove(String userId) {
        sessions.remove(userId);
    }

    public Optional<WebSocketSession> get(String userId) {
        return Optional.ofNullable(sessions.get(userId));
    }
}

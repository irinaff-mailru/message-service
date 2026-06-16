package com.messaging.ms.ws;

/** Входящее по WebSocket личное сообщение от отправителя. */
public record IncomingMessage(String recipientId, String text) {
}

package com.messaging.ms.service;

/** Некорректное входящее сообщение (пустой текст или превышение лимита длины). */
public class InvalidMessageException extends RuntimeException {

    public InvalidMessageException(String message) {
        super(message);
    }
}

package com.messaging.common.web;

/**
 * Бросается сервисным слоем, когда запрошенный ресурс отсутствует.
 * Маппится в {@code 404 NOT_FOUND} в {@link GlobalExceptionHandler}.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}

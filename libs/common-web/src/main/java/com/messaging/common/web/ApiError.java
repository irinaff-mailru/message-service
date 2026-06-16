package com.messaging.common.web;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;

/**
 * Единый формат тела ошибки REST API.
 *
 * @param timestamp момент формирования ответа
 * @param status    HTTP-статус (числовой)
 * @param code      машиночитаемый код ошибки (например {@code VALIDATION_ERROR})
 * @param message   человекочитаемое сообщение
 * @param details   уточнения (например список ошибок валидации полей); никогда не {@code null}
 */
public record ApiError(
        OffsetDateTime timestamp,
        int status,
        String code,
        String message,
        List<String> details
) {

    public static ApiError of(HttpStatus status, String code, String message, List<String> details) {
        return new ApiError(
                OffsetDateTime.now(),
                status.value(),
                code,
                message,
                details == null ? List.of() : List.copyOf(details)
        );
    }
}

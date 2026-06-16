package com.messaging.user.web;

import java.util.List;

import com.messaging.common.web.ApiError;
import com.messaging.user.service.InvalidCredentialsException;
import com.messaging.user.service.UsernameAlreadyTakenException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Доменные исключения User Service. Более специфичные, чем catch-all в common-web,
 * поэтому Spring выбирает именно их.
 */
@RestControllerAdvice
public class UserExceptionHandler {

    @ExceptionHandler(UsernameAlreadyTakenException.class)
    public ResponseEntity<ApiError> handleUsernameTaken(UsernameAlreadyTakenException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiError.of(HttpStatus.CONFLICT, "USERNAME_TAKEN", ex.getMessage(), List.of()));
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiError> handleInvalidCredentials(InvalidCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiError.of(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", ex.getMessage(), List.of()));
    }
}

package com.messaging.user.service;

/** Неверный username или пароль при логине. Маппится в 401 UNAUTHORIZED. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid username or password");
    }
}

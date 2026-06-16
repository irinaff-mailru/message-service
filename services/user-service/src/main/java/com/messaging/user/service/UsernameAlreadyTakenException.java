package com.messaging.user.service;

/** Регистрация с уже занятым username. Маппится в 409 CONFLICT. */
public class UsernameAlreadyTakenException extends RuntimeException {

    public UsernameAlreadyTakenException(String username) {
        super("Username already taken: " + username);
    }
}

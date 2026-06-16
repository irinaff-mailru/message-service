package com.messaging.webapp;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Smoke-тесты отдачи статики: страницы логина/домашней и JS-клиент доступны и не пусты.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StaticContentIT {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void loginPageIsServed() {
        ResponseEntity<String> response = restTemplate.getForEntity("/login.html", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("Регистрация", "Вход");
    }

    @Test
    void homePageIsServed() {
        ResponseEntity<String> response = restTemplate.getForEntity("/home.html", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("Беседы и каналы");
    }

    @Test
    void appJsClientIsServed() {
        ResponseEntity<String> response = restTemplate.getForEntity("/app.js", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("ChatSocket", "getHomepage");
    }

    @Test
    void rootRedirectsToLogin() {
        ResponseEntity<String> response = restTemplate.getForEntity("/", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("login.html");
    }
}

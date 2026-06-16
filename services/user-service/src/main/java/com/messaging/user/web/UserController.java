package com.messaging.user.web;

import java.util.List;

import com.messaging.user.api.UsersApi;
import com.messaging.user.api.model.AuthResponse;
import com.messaging.user.api.model.LoginRequest;
import com.messaging.user.api.model.SignUpRequest;
import com.messaging.user.api.model.UserSummary;
import com.messaging.user.service.UserService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class UserController implements UsersApi {

    private final UserService userService;

    @Override
    public ResponseEntity<AuthResponse> signUp(SignUpRequest signUpRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.signUp(signUpRequest));
    }

    @Override
    public ResponseEntity<AuthResponse> login(LoginRequest loginRequest) {
        return ResponseEntity.ok(userService.login(loginRequest));
    }

    @Override
    public ResponseEntity<List<UserSummary>> searchUser(String username) {
        return ResponseEntity.ok(userService.search(username));
    }
}

package com.messaging.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import com.messaging.common.security.JwtService;
import com.messaging.user.api.model.AuthResponse;
import com.messaging.user.api.model.LoginRequest;
import com.messaging.user.api.model.SignUpRequest;
import com.messaging.user.domain.User;
import com.messaging.user.mapper.UserMapper;
import com.messaging.user.repository.UserRepository;
import com.messaging.user.storage.AvatarStorage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository repository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private UserMapper mapper;
    @Mock
    private AvatarStorage avatarStorage;

    @InjectMocks
    private UserService service;

    private SignUpRequest signUpRequest() {
        return new SignUpRequest().username("alice").password("password123");
    }

    @Test
    void signUpHashesPasswordAndIssuesToken() {
        UUID id = UUID.randomUUID();
        when(repository.existsByUsername("alice")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(repository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(id);
            return u;
        });
        when(jwtService.issueToken(id.toString())).thenReturn("jwt-token");

        AuthResponse response = service.signUp(signUpRequest());

        assertThat(response.getUserId()).isEqualTo(id);
        assertThat(response.getUsername()).isEqualTo("alice");
        assertThat(response.getToken()).isEqualTo("jwt-token");
        verify(repository).save(any(User.class));
    }

    @Test
    void signUpRejectsDuplicateUsername() {
        when(repository.existsByUsername("alice")).thenReturn(true);

        assertThatThrownBy(() -> service.signUp(signUpRequest()))
                .isInstanceOf(UsernameAlreadyTakenException.class);

        verify(repository, never()).save(any());
        verify(jwtService, never()).issueToken(anyString());
    }

    @Test
    void loginIssuesTokenForValidCredentials() {
        UUID id = UUID.randomUUID();
        User user = new User();
        user.setId(id);
        user.setUsername("alice");
        user.setPasswordHash("hashed");
        when(repository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hashed")).thenReturn(true);
        when(jwtService.issueToken(id.toString())).thenReturn("jwt-token");

        AuthResponse response = service.login(new LoginRequest().username("alice").password("password123"));

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getUserId()).isEqualTo(id);
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername("alice");
        user.setPasswordHash("hashed");
        when(repository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> service.login(new LoginRequest().username("alice").password("wrong")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(jwtService, never()).issueToken(anyString());
    }

    @Test
    void loginRejectsUnknownUser() {
        when(repository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest().username("ghost").password("password123")))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}

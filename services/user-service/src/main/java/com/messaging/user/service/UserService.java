package com.messaging.user.service;

import java.util.List;
import java.util.UUID;

import com.messaging.common.security.JwtService;
import com.messaging.common.web.ResourceNotFoundException;
import com.messaging.user.api.model.AuthResponse;
import com.messaging.user.api.model.LoginRequest;
import com.messaging.user.api.model.SignUpRequest;
import com.messaging.user.api.model.UserSummary;
import com.messaging.user.domain.User;
import com.messaging.user.mapper.UserMapper;
import com.messaging.user.repository.UserRepository;
import com.messaging.user.storage.AvatarStorage;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserMapper mapper;
    private final AvatarStorage avatarStorage;

    @Transactional
    public AuthResponse signUp(SignUpRequest request) {
        if (repository.existsByUsername(request.getUsername())) {
            throw new UsernameAlreadyTakenException(request.getUsername());
        }
        User user = new User();
        user.setUsername(request.getUsername());
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));

        User saved = repository.save(user);
        return authResponse(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = repository.findByUsername(request.getUsername())
                .orElseThrow(InvalidCredentialsException::new);
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        return authResponse(user);
    }

    @Transactional(readOnly = true)
    public List<UserSummary> search(String username) {
        return repository.findByUsername(username)
                .map(mapper::toSummary)
                .map(List::of)
                .orElseGet(List::of);
    }

    @Transactional
    public String updateAvatar(UUID userId, byte[] content, String contentType) {
        User user = repository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        String url = avatarStorage.upload(userId, content, contentType);
        user.setProfileUrl(url);
        return url;
    }

    private AuthResponse authResponse(User user) {
        String token = jwtService.issueToken(user.getId().toString());
        return new AuthResponse()
                .userId(user.getId())
                .username(user.getUsername())
                .token(token);
    }
}

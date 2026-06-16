package com.messaging.user.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import com.messaging.common.security.JwtService;
import com.messaging.common.web.GlobalExceptionHandler;
import com.messaging.user.api.model.AuthResponse;
import com.messaging.user.api.model.UserSummary;
import com.messaging.user.config.SecurityConfig;
import com.messaging.user.service.InvalidCredentialsException;
import com.messaging.user.service.UserService;
import com.messaging.user.service.UsernameAlreadyTakenException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, UserExceptionHandler.class, GlobalExceptionHandler.class})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;
    @MockBean
    private JwtService jwtService;

    @Test
    void signUpReturnsCreatedWithToken() throws Exception {
        UUID id = UUID.randomUUID();
        when(userService.signUp(any())).thenReturn(
                new AuthResponse().userId(id).username("alice").token("jwt"));

        mockMvc.perform(post("/api/users/signup")
                        .contentType("application/json")
                        .content("{\"username\":\"alice\",\"password\":\"password123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("jwt"))
                .andExpect(jsonPath("$.username").value("alice"));
    }

    @Test
    void signUpWithBlankUsernameReturnsValidationError() throws Exception {
        mockMvc.perform(post("/api/users/signup")
                        .contentType("application/json")
                        .content("{\"username\":\"\",\"password\":\"password123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void signUpWithTakenUsernameReturnsConflict() throws Exception {
        when(userService.signUp(any())).thenThrow(new UsernameAlreadyTakenException("alice"));

        mockMvc.perform(post("/api/users/signup")
                        .contentType("application/json")
                        .content("{\"username\":\"alice\",\"password\":\"password123\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));
    }

    @Test
    void loginWithBadCredentialsReturnsUnauthorized() throws Exception {
        when(userService.login(any())).thenThrow(new InvalidCredentialsException());

        mockMvc.perform(post("/api/users/login")
                        .contentType("application/json")
                        .content("{\"username\":\"alice\",\"password\":\"wrongpass\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void searchWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/users/search").param("username", "alice"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void searchWithValidTokenReturnsResults() throws Exception {
        when(jwtService.parseSubject("good-token")).thenReturn(UUID.randomUUID().toString());
        when(userService.search(eq("alice"))).thenReturn(
                List.of(new UserSummary().userId(UUID.randomUUID()).username("alice")));

        mockMvc.perform(get("/api/users/search")
                        .param("username", "alice")
                        .header("Authorization", "Bearer good-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("alice"));
    }
}

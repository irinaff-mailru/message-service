package com.messaging.connection.web;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import com.messaging.common.web.GlobalExceptionHandler;
import com.messaging.connection.service.ConnectionRegistryService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ConnectionController.class)
@Import(GlobalExceptionHandler.class)
class ConnectionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ConnectionRegistryService registry;

    @Test
    void registerReturnsNoContent() throws Exception {
        mockMvc.perform(post("/api/connections")
                        .contentType("application/json")
                        .content("{\"userId\":\"user-1\",\"instanceId\":\"ms-a\"}"))
                .andExpect(status().isNoContent());

        verify(registry).register(eq("user-1"), eq("ms-a"));
    }

    @Test
    void registerWithMissingFieldsReturnsValidationError() throws Exception {
        mockMvc.perform(post("/api/connections")
                        .contentType("application/json")
                        .content("{\"userId\":\"user-1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void lookupReturnsInstanceWhenOnline() throws Exception {
        when(registry.lookup("user-1")).thenReturn(Optional.of("ms-a"));

        mockMvc.perform(get("/api/connections/user-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("user-1"))
                .andExpect(jsonPath("$.instanceId").value("ms-a"));
    }

    @Test
    void lookupReturnsNotFoundWhenOffline() throws Exception {
        when(registry.lookup("ghost")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/connections/ghost"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void onlineStatusReflectsRegistry() throws Exception {
        when(registry.isOnline("user-1")).thenReturn(true);

        mockMvc.perform(get("/api/connections/user-1/online"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.online").value(true));
    }

    @Test
    void unregisterReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/connections/user-1"))
                .andExpect(status().isNoContent());

        verify(registry).unregister("user-1");
    }
}

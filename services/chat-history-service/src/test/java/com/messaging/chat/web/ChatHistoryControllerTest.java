package com.messaging.chat.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import com.messaging.chat.api.model.ChatMessage;
import com.messaging.chat.service.ChatHistoryService;
import com.messaging.common.web.GlobalExceptionHandler;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ChatHistoryController.class)
@Import(GlobalExceptionHandler.class)
class ChatHistoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ChatHistoryService service;

    @Test
    void storeMessageReturnsCreated() throws Exception {
        when(service.store(any())).thenReturn(new ChatMessage()
                .messageId("m1").senderId("alice").recipientId("bob")
                .timestamp(OffsetDateTime.now(ZoneOffset.UTC)).text("hi"));

        mockMvc.perform(post("/api/chat/messages")
                        .contentType("application/json")
                        .content("{\"senderId\":\"alice\",\"recipientId\":\"bob\",\"text\":\"hi\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.messageId").value("m1"))
                .andExpect(jsonPath("$.text").value("hi"));
    }

    @Test
    void storeMessageWithBlankTextReturnsValidationError() throws Exception {
        mockMvc.perform(post("/api/chat/messages")
                        .contentType("application/json")
                        .content("{\"senderId\":\"alice\",\"recipientId\":\"bob\",\"text\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void getHomepageReturnsMessages() throws Exception {
        when(service.getHomepage("bob")).thenReturn(List.of(new ChatMessage()
                .messageId("m1").senderId("alice").recipientId("bob")
                .timestamp(OffsetDateTime.now(ZoneOffset.UTC)).text("hi")));

        mockMvc.perform(get("/api/chat/homepage").param("userId", "bob"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].text").value("hi"));
    }
}

package com.messaging.chat.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.messaging.chat.api.model.ChatMessage;
import com.messaging.chat.api.model.StoreMessageRequest;
import com.messaging.chat.client.GroupsChannelsClient;
import com.messaging.chat.repository.ChatMessageRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

@SpringBootTest
@Testcontainers
class ChatHistoryServiceIT {

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @DynamicPropertySource
    static void mongoProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongo::getReplicaSetUrl);
    }

    @Autowired
    private ChatHistoryService service;
    @Autowired
    private ChatMessageRepository repository;
    @MockBean
    private GroupsChannelsClient groupsChannelsClient;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    private StoreMessageRequest message(String sender, String recipient, String text) {
        return new StoreMessageRequest().senderId(sender).recipientId(recipient).text(text);
    }

    @Test
    void storesMessageWithGeneratedIdAndTimestamp() {
        ChatMessage stored = service.store(message("alice", "bob", "hi"));

        assertThat(stored.getMessageId()).isNotBlank();
        assertThat(stored.getTimestamp()).isNotNull();
        assertThat(stored.getText()).isEqualTo("hi");
    }

    @Test
    void getHomepageReturnsMissedMessagesSortedAndMarksDelivered() {
        service.store(message("alice", "bob", "first"));
        service.store(message("alice", "bob", "second"));
        service.store(message("alice", "carol", "other-recipient"));

        List<ChatMessage> missed = service.getHomepage("bob");

        assertThat(missed).extracting(ChatMessage::getText).containsExactly("first", "second");

        // Повторный вызов — сообщения уже доставлены, пусто.
        assertThat(service.getHomepage("bob")).isEmpty();
    }
}

package com.messaging.chat.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.messaging.chat.api.model.ChatMessage;
import com.messaging.chat.domain.ChatMessageDocument;
import com.messaging.chat.repository.ChatMessageRepository;
import com.messaging.chat.repository.ReadPointerRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexInfo;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@Testcontainers
class ChatHistoryGroupChannelIT {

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
    @Autowired
    private ReadPointerRepository readPointerRepository;
    @Autowired
    private MongoTemplate mongoTemplate;

    @BeforeEach
    void clean() {
        repository.deleteAll();
        readPointerRepository.deleteAll();
    }

    @Test
    void storesChannelMessageOnceWithoutRecipientCopies() {
        service.storeChannelMessage("alice", "c1", "first");
        service.storeChannelMessage("alice", "c1", "second");

        List<ChatMessageDocument> stored = repository.findByChannelIdOrderByIdAsc("c1");
        assertThat(stored).hasSize(2);
        assertThat(stored).allSatisfy(doc -> {
            assertThat(doc.getChannelId()).isEqualTo("c1");
            assertThat(doc.getRecipientId()).isNull();
        });
    }

    @Test
    void channelMissedReturnedByOffsetAndPointerAdvances() {
        service.storeChannelMessage("alice", "c1", "m1");
        service.storeChannelMessage("alice", "c1", "m2");
        service.storeChannelMessage("alice", "c1", "m3");

        // первый заход подписчика — все сообщения канала
        assertThat(service.getChannelMissed("bob", "c1"))
                .extracting(ChatMessage::getText).containsExactly("m1", "m2", "m3");
        // повторный заход — ничего нового
        assertThat(service.getChannelMissed("bob", "c1")).isEmpty();

        // новая публикация — только она пропущена для bob
        service.storeChannelMessage("alice", "c1", "m4");
        assertThat(service.getChannelMissed("bob", "c1"))
                .extracting(ChatMessage::getText).containsExactly("m4");
    }

    @Test
    void groupMessageRetrievedByRecipientViaHomepage() {
        service.storeGroupMessage("alice", "bob", "g1", "hello group");
        service.storeGroupMessage("alice", "carol", "g1", "hello group");

        assertThat(service.getHomepage("bob"))
                .extracting(ChatMessage::getText).containsExactly("hello group");
        // повторно — уже доставлено
        assertThat(service.getHomepage("bob")).isEmpty();
    }

    @Test
    void channelHistoryIsCachedAndEvictedOnPublish() {
        service.storeChannelMessage("alice", "cx", "one");
        assertThat(service.getChannelHistory("cx")).hasSize(1);

        // прямая вставка в обход сервиса (без eviction) — кэш отдаёт прежний результат
        ChatMessageDocument sneaky = new ChatMessageDocument();
        sneaky.setChannelId("cx");
        sneaky.setText("sneaky");
        repository.save(sneaky);
        assertThat(service.getChannelHistory("cx")).hasSize(1);

        // публикация через сервис инвалидирует кэш
        service.storeChannelMessage("alice", "cx", "two");
        assertThat(service.getChannelHistory("cx")).hasSize(3);
    }

    @Test
    void compoundHashedIndexesAreCreated() {
        List<String> indexNames = mongoTemplate.indexOps(ChatMessageDocument.class)
                .getIndexInfo().stream().map(IndexInfo::getName).toList();

        assertThat(indexNames).contains("idx_group_message", "idx_channel_message");
    }
}

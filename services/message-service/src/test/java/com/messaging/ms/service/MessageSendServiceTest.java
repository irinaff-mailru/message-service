package com.messaging.ms.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.messaging.ms.client.ChatHistoryClient;
import com.messaging.ms.client.ConnectionManagerClient;
import com.messaging.ms.client.GroupsChannelsClient;
import com.messaging.ms.kafka.MessageEnvelope;
import com.messaging.ms.kafka.MessageProducer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MessageSendServiceTest {

    @Mock
    private ChatHistoryClient chatHistoryClient;
    @Mock
    private ConnectionManagerClient connectionManagerClient;
    @Mock
    private GroupsChannelsClient groupsChannelsClient;
    @Mock
    private MessageProducer messageProducer;

    @InjectMocks
    private MessageSendService service;

    private final MessageEnvelope stored =
            new MessageEnvelope("m1", "alice", "bob", "hi", Instant.now());

    private MessageEnvelope groupCopy(String recipientId) {
        return new MessageEnvelope("m-" + recipientId, "alice", recipientId, "g1", null, "hey", Instant.now());
    }

    @Test
    void onlineRecipientPersistsAndPublishes() {
        when(chatHistoryClient.store("alice", "bob", "hi")).thenReturn(stored);
        when(connectionManagerClient.lookup("bob")).thenReturn(Optional.of("ms-b"));

        service.send("alice", "bob", "hi");

        verify(chatHistoryClient).store("alice", "bob", "hi");
        verify(messageProducer).publish("ms-b", stored);
    }

    @Test
    void offlineRecipientPersistsOnly() {
        when(chatHistoryClient.store("alice", "bob", "hi")).thenReturn(stored);
        when(connectionManagerClient.lookup("bob")).thenReturn(Optional.empty());

        service.send("alice", "bob", "hi");

        verify(chatHistoryClient).store("alice", "bob", "hi");
        verify(messageProducer, never()).publish(any(), any());
    }

    @Test
    void rejectsTextOverLimitWithoutSideEffects() {
        String tooLong = "x".repeat(MessageSendService.MAX_TEXT_LENGTH + 1);

        assertThatThrownBy(() -> service.send("alice", "bob", tooLong))
                .isInstanceOf(InvalidMessageException.class);

        verifyNoInteractions(chatHistoryClient, connectionManagerClient, messageProducer);
    }

    @Test
    void groupFanOutStoresForAllMembersAndPushesOnlyOnline() {
        // состав: alice (отправитель), bob (online), carol (offline)
        when(groupsChannelsClient.getGroupUsers("g1")).thenReturn(List.of("alice", "bob", "carol"));
        when(chatHistoryClient.storeGroupMessage("alice", "bob", "g1", "hey")).thenReturn(groupCopy("bob"));
        when(chatHistoryClient.storeGroupMessage("alice", "carol", "g1", "hey")).thenReturn(groupCopy("carol"));
        when(connectionManagerClient.lookup("bob")).thenReturn(Optional.of("ms-b"));
        when(connectionManagerClient.lookup("carol")).thenReturn(Optional.empty());

        service.sendToGroup("alice", "g1", "hey");

        // отправителю копия не сохраняется
        verify(chatHistoryClient, never()).storeGroupMessage(any(), eq("alice"), any(), any());
        // bob и carol получили сохранённую копию
        verify(chatHistoryClient).storeGroupMessage("alice", "bob", "g1", "hey");
        verify(chatHistoryClient).storeGroupMessage("alice", "carol", "g1", "hey");
        // push только online-получателю bob
        verify(messageProducer).publish(eq("ms-b"), any());
        verify(messageProducer, never()).publish(eq(null), any());
    }

    @Test
    void groupWithOnlySenderProducesNoStoresOrPush() {
        when(groupsChannelsClient.getGroupUsers("g1")).thenReturn(List.of("alice"));

        service.sendToGroup("alice", "g1", "hey");

        verifyNoInteractions(chatHistoryClient, messageProducer);
    }

    @Test
    void rejectsGroupMessageWithBlankGroupId() {
        assertThatThrownBy(() -> service.sendToGroup("alice", " ", "hey"))
                .isInstanceOf(InvalidMessageException.class);

        verifyNoInteractions(groupsChannelsClient, chatHistoryClient, messageProducer);
    }
}

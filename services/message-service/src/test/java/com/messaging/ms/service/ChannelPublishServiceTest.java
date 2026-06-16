package com.messaging.ms.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChannelPublishServiceTest {

    @Mock
    private ChatHistoryClient chatHistoryClient;
    @Mock
    private ConnectionManagerClient connectionManagerClient;
    @Mock
    private GroupsChannelsClient groupsChannelsClient;
    @Mock
    private MessageProducer messageProducer;

    @InjectMocks
    private ChannelPublishService service;

    private final MessageEnvelope stored =
            new MessageEnvelope("cm1", "alice", null, null, "c1", "news", Instant.now());

    @Test
    void storesOnceAndPushesOnlyToActiveSubscribers() {
        when(chatHistoryClient.storeChannelMessage("alice", "c1", "news")).thenReturn(stored);
        // alice (отправитель/владелец), bob online, carol online, dave offline
        when(groupsChannelsClient.getChannelSubscribers("c1"))
                .thenReturn(List.of("alice", "bob", "carol", "dave"));
        when(connectionManagerClient.lookup("bob")).thenReturn(Optional.of("inst-b"));
        when(connectionManagerClient.lookup("carol")).thenReturn(Optional.of("inst-c"));
        when(connectionManagerClient.lookup("dave")).thenReturn(Optional.empty());

        service.publish("alice", "c1", "news");

        // Сохранение строго один раз (анти-fan-out).
        verify(chatHistoryClient, times(1)).storeChannelMessage("alice", "c1", "news");
        // Push только активным bob и carol.
        verify(messageProducer).publish(eq("inst-b"), any());
        verify(messageProducer).publish(eq("inst-c"), any());
        verify(messageProducer, times(2)).publish(any(), any());
        // Read-pointer продвигается только доставленным онлайн-подписчикам.
        verify(chatHistoryClient).advanceReadPointer("bob", "c1", "cm1");
        verify(chatHistoryClient).advanceReadPointer("carol", "c1", "cm1");
        verify(chatHistoryClient, never()).advanceReadPointer(eq("dave"), any(), any());
    }

    @Test
    void pushEnvelopeCarriesChannelIdAndPerSubscriberRecipient() {
        when(chatHistoryClient.storeChannelMessage("alice", "c1", "news")).thenReturn(stored);
        when(groupsChannelsClient.getChannelSubscribers("c1")).thenReturn(List.of("bob"));
        when(connectionManagerClient.lookup("bob")).thenReturn(Optional.of("inst-b"));

        service.publish("alice", "c1", "news");

        ArgumentCaptor<MessageEnvelope> captor = ArgumentCaptor.forClass(MessageEnvelope.class);
        verify(messageProducer).publish(eq("inst-b"), captor.capture());
        MessageEnvelope push = captor.getValue();
        org.assertj.core.api.Assertions.assertThat(push.channelId()).isEqualTo("c1");
        org.assertj.core.api.Assertions.assertThat(push.recipientId()).isEqualTo("bob");
        org.assertj.core.api.Assertions.assertThat(push.messageId()).isEqualTo("cm1");
    }

    @Test
    void rejectsBlankChannelIdWithoutSideEffects() {
        assertThatThrownBy(() -> service.publish("alice", " ", "news"))
                .isInstanceOf(InvalidMessageException.class);

        verifyNoInteractions(chatHistoryClient, groupsChannelsClient, connectionManagerClient, messageProducer);
    }
}

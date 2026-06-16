package com.messaging.chat.grpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import com.messaging.chat.service.ChatHistoryService;
import com.messaging.grpc.chat.ChatMessage;
import com.messaging.grpc.chat.StoreChannelMessageRequest;
import com.messaging.grpc.chat.StoreMessageRequest;
import com.messaging.grpc.chat.UpdateReadPointerRequest;
import com.messaging.grpc.chat.UpdateReadPointerResponse;

import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChatHistoryGrpcServiceImplTest {

    @Mock
    private ChatHistoryService service;
    @InjectMocks
    private ChatHistoryGrpcServiceImpl grpcService;

    private com.messaging.chat.api.model.ChatMessage dto(String id) {
        return new com.messaging.chat.api.model.ChatMessage()
                .messageId(id).senderId("alice").recipientId("bob")
                .timestamp(OffsetDateTime.of(2026, 6, 16, 0, 0, 0, 0, ZoneOffset.UTC)).text("hi");
    }

    @Test
    void personalMessageRoutesToStore() {
        when(service.store(any())).thenReturn(dto("m1"));
        CapturingObserver<ChatMessage> observer = new CapturingObserver<>();

        grpcService.storeMessage(StoreMessageRequest.newBuilder()
                .setSenderId("alice").setRecipientId("bob").setText("hi").build(), observer);

        assertThat(observer.value().getMessageId()).isEqualTo("m1");
        assertThat(observer.value().getTimestamp()).isNotBlank();
    }

    @Test
    void groupMessageRoutesToStoreGroupMessage() {
        when(service.storeGroupMessage("alice", "bob", "g1", "hi")).thenReturn(dto("mg"));
        CapturingObserver<ChatMessage> observer = new CapturingObserver<>();

        grpcService.storeMessage(StoreMessageRequest.newBuilder()
                .setSenderId("alice").setRecipientId("bob").setGroupId("g1").setText("hi").build(), observer);

        assertThat(observer.value().getMessageId()).isEqualTo("mg");
        assertThat(observer.value().getGroupId()).isEmpty(); // dto без groupId -> пустая строка
    }

    @Test
    void channelMessageRoutesToStoreChannelMessage() {
        com.messaging.chat.api.model.ChatMessage channelDto = new com.messaging.chat.api.model.ChatMessage()
                .messageId("mc").senderId("alice").channelId("c1")
                .timestamp(OffsetDateTime.now(ZoneOffset.UTC)).text("news");
        when(service.storeChannelMessage("alice", "c1", "news")).thenReturn(channelDto);
        CapturingObserver<ChatMessage> observer = new CapturingObserver<>();

        grpcService.storeChannelMessage(StoreChannelMessageRequest.newBuilder()
                .setSenderId("alice").setChannelId("c1").setText("news").build(), observer);

        assertThat(observer.value().getChannelId()).isEqualTo("c1");
    }

    @Test
    void updateReadPointerDelegates() {
        CapturingObserver<UpdateReadPointerResponse> observer = new CapturingObserver<>();

        grpcService.updateReadPointer(UpdateReadPointerRequest.newBuilder()
                .setUserId("bob").setChannelId("c1").setLastReadMessageId("m9").build(), observer);

        verify(service).updateReadPointer("bob", "c1", "m9");
        assertThat(observer.completed).isTrue();
    }

    private static final class CapturingObserver<T> implements StreamObserver<T> {
        private final List<T> values = new ArrayList<>();
        private boolean completed;

        @Override
        public void onNext(T value) {
            values.add(value);
        }

        @Override
        public void onError(Throwable t) {
            throw new AssertionError(t);
        }

        @Override
        public void onCompleted() {
            completed = true;
        }

        T value() {
            return values.get(0);
        }
    }
}

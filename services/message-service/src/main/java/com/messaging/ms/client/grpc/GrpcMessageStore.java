package com.messaging.ms.client.grpc;

import java.time.Instant;

import com.messaging.grpc.chat.ChatHistoryGrpcServiceGrpc;
import com.messaging.grpc.chat.ChatMessage;
import com.messaging.grpc.chat.StoreChannelMessageRequest;
import com.messaging.grpc.chat.StoreMessageRequest;
import com.messaging.grpc.chat.UpdateReadPointerRequest;
import com.messaging.ms.client.MessageStore;
import com.messaging.ms.kafka.MessageEnvelope;

import io.grpc.Channel;

/** gRPC-реализация {@link MessageStore} (Chat History). */
public class GrpcMessageStore implements MessageStore {

    private final ChatHistoryGrpcServiceGrpc.ChatHistoryGrpcServiceBlockingStub stub;

    public GrpcMessageStore(Channel channel) {
        this.stub = ChatHistoryGrpcServiceGrpc.newBlockingStub(channel);
    }

    @Override
    public MessageEnvelope store(String senderId, String recipientId, String text) {
        return toEnvelope(stub.storeMessage(StoreMessageRequest.newBuilder()
                .setSenderId(senderId).setRecipientId(recipientId).setText(text).build()));
    }

    @Override
    public MessageEnvelope storeGroupMessage(String senderId, String recipientId, String groupId, String text) {
        return toEnvelope(stub.storeMessage(StoreMessageRequest.newBuilder()
                .setSenderId(senderId).setRecipientId(recipientId).setGroupId(groupId).setText(text).build()));
    }

    @Override
    public MessageEnvelope storeChannelMessage(String senderId, String channelId, String text) {
        return toEnvelope(stub.storeChannelMessage(StoreChannelMessageRequest.newBuilder()
                .setSenderId(senderId).setChannelId(channelId).setText(text).build()));
    }

    @Override
    public void advanceReadPointer(String userId, String channelId, String lastReadMessageId) {
        stub.updateReadPointer(UpdateReadPointerRequest.newBuilder()
                .setUserId(userId).setChannelId(channelId).setLastReadMessageId(lastReadMessageId).build());
    }

    private MessageEnvelope toEnvelope(ChatMessage m) {
        return new MessageEnvelope(
                emptyToNull(m.getMessageId()),
                emptyToNull(m.getSenderId()),
                emptyToNull(m.getRecipientId()),
                emptyToNull(m.getGroupId()),
                emptyToNull(m.getChannelId()),
                emptyToNull(m.getText()),
                m.getTimestamp().isEmpty() ? null : Instant.parse(m.getTimestamp()));
    }

    private static String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }
}

package com.messaging.chat.grpc;

import com.messaging.chat.api.model.StoreMessageRequest;
import com.messaging.chat.service.ChatHistoryService;
import com.messaging.grpc.chat.ChatHistoryGrpcServiceGrpc;
import com.messaging.grpc.chat.ChatMessage;
import com.messaging.grpc.chat.StoreChannelMessageRequest;
import com.messaging.grpc.chat.UpdateReadPointerRequest;
import com.messaging.grpc.chat.UpdateReadPointerResponse;

import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * gRPC-фасад Chat History (рядом с REST). Делегирует в тот же {@link ChatHistoryService}.
 */
@Component
@RequiredArgsConstructor
public class ChatHistoryGrpcServiceImpl extends ChatHistoryGrpcServiceGrpc.ChatHistoryGrpcServiceImplBase {

    private final ChatHistoryService service;

    @Override
    public void storeMessage(com.messaging.grpc.chat.StoreMessageRequest request,
                             StreamObserver<ChatMessage> responseObserver) {
        com.messaging.chat.api.model.ChatMessage stored;
        if (request.getGroupId().isBlank()) {
            stored = service.store(new StoreMessageRequest()
                    .senderId(request.getSenderId())
                    .recipientId(request.getRecipientId())
                    .text(request.getText()));
        } else {
            stored = service.storeGroupMessage(
                    request.getSenderId(), request.getRecipientId(), request.getGroupId(), request.getText());
        }
        responseObserver.onNext(toGrpc(stored));
        responseObserver.onCompleted();
    }

    @Override
    public void storeChannelMessage(StoreChannelMessageRequest request,
                                    StreamObserver<ChatMessage> responseObserver) {
        com.messaging.chat.api.model.ChatMessage stored =
                service.storeChannelMessage(request.getSenderId(), request.getChannelId(), request.getText());
        responseObserver.onNext(toGrpc(stored));
        responseObserver.onCompleted();
    }

    @Override
    public void updateReadPointer(UpdateReadPointerRequest request,
                                  StreamObserver<UpdateReadPointerResponse> responseObserver) {
        service.updateReadPointer(request.getUserId(), request.getChannelId(), request.getLastReadMessageId());
        responseObserver.onNext(UpdateReadPointerResponse.getDefaultInstance());
        responseObserver.onCompleted();
    }

    private ChatMessage toGrpc(com.messaging.chat.api.model.ChatMessage dto) {
        return ChatMessage.newBuilder()
                .setMessageId(nullSafe(dto.getMessageId()))
                .setSenderId(nullSafe(dto.getSenderId()))
                .setRecipientId(nullSafe(dto.getRecipientId()))
                .setGroupId(nullSafe(dto.getGroupId()))
                .setChannelId(nullSafe(dto.getChannelId()))
                .setText(nullSafe(dto.getText()))
                .setTimestamp(dto.getTimestamp() == null ? "" : dto.getTimestamp().toString())
                .build();
    }

    private static String nullSafe(String value) {
        return value == null ? "" : value;
    }
}

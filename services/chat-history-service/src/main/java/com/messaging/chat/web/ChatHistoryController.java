package com.messaging.chat.web;

import java.util.List;

import com.messaging.chat.api.ChatApi;
import com.messaging.chat.api.model.ChatMessage;
import com.messaging.chat.api.model.StoreChannelMessageRequest;
import com.messaging.chat.api.model.StoreMessageRequest;
import com.messaging.chat.api.model.UpdateReadPointerRequest;
import com.messaging.chat.service.ChatHistoryService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ChatHistoryController implements ChatApi {

    private final ChatHistoryService service;

    @Override
    public ResponseEntity<ChatMessage> storeMessage(StoreMessageRequest storeMessageRequest) {
        ChatMessage stored = storeMessageRequest.getGroupId() == null
                ? service.store(storeMessageRequest)
                : service.storeGroupMessage(
                        storeMessageRequest.getSenderId(),
                        storeMessageRequest.getRecipientId(),
                        storeMessageRequest.getGroupId(),
                        storeMessageRequest.getText());
        return ResponseEntity.status(HttpStatus.CREATED).body(stored);
    }

    @Override
    public ResponseEntity<ChatMessage> storeChannelMessage(StoreChannelMessageRequest storeChannelMessageRequest) {
        ChatMessage stored = service.storeChannelMessage(
                storeChannelMessageRequest.getSenderId(),
                storeChannelMessageRequest.getChannelId(),
                storeChannelMessageRequest.getText());
        return ResponseEntity.status(HttpStatus.CREATED).body(stored);
    }

    @Override
    public ResponseEntity<Void> updateReadPointer(String channelId, UpdateReadPointerRequest updateReadPointerRequest) {
        service.updateReadPointer(
                updateReadPointerRequest.getUserId(),
                channelId,
                updateReadPointerRequest.getLastReadMessageId());
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<List<ChatMessage>> getHomepage(String userId) {
        return ResponseEntity.ok(service.getHomepage(userId));
    }
}

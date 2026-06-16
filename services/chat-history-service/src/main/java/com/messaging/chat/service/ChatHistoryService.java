package com.messaging.chat.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.messaging.chat.api.model.ChatMessage;
import com.messaging.chat.api.model.StoreMessageRequest;
import com.messaging.chat.domain.ChatMessageDocument;
import com.messaging.chat.mapper.ChatMessageMapper;
import com.messaging.chat.repository.ChatMessageRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ChatHistoryService {

    private final ChatMessageRepository repository;
    private final ChatMessageMapper mapper;

    /** Сохраняет личное сообщение как недоставленное. */
    public ChatMessage store(StoreMessageRequest request) {
        ChatMessageDocument document = new ChatMessageDocument();
        document.setId(UUID.randomUUID().toString());
        document.setSenderId(request.getSenderId());
        document.setRecipientId(request.getRecipientId());
        document.setText(request.getText());
        document.setTimestamp(Instant.now());
        document.setDelivered(false);
        return mapper.toDto(repository.save(document));
    }

    /** Возвращает пропущенные сообщения получателя и помечает их доставленными. */
    public List<ChatMessage> getHomepage(String userId) {
        List<ChatMessageDocument> missed =
                repository.findByRecipientIdAndDeliveredFalseOrderByTimestampAsc(userId);
        missed.forEach(message -> message.setDelivered(true));
        repository.saveAll(missed);
        return missed.stream().map(mapper::toDto).toList();
    }
}

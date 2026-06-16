package com.messaging.chat.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.messaging.chat.api.model.ChatMessage;
import com.messaging.chat.api.model.StoreMessageRequest;
import com.messaging.chat.client.GroupsChannelsClient;
import com.messaging.chat.domain.ChatMessageDocument;
import com.messaging.chat.domain.ReadPointerDocument;
import com.messaging.chat.mapper.ChatMessageMapper;
import com.messaging.chat.repository.ChatMessageRepository;
import com.messaging.chat.repository.ReadPointerRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ChatHistoryService {

    private static final System.Logger log = System.getLogger(ChatHistoryService.class.getName());

    private final ChatMessageRepository repository;
    private final ReadPointerRepository readPointerRepository;
    private final GroupsChannelsClient groupsChannelsClient;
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

    /**
     * Сохраняет копию группового сообщения на получателя (fan-out хранения для групп).
     * Несёт group_id для индексации; пропущенное забирается через {@link #getHomepage(String)}.
     */
    public ChatMessage storeGroupMessage(String senderId, String recipientId, String groupId, String text) {
        ChatMessageDocument document = new ChatMessageDocument();
        document.setId(UUID.randomUUID().toString());
        document.setSenderId(senderId);
        document.setRecipientId(recipientId);
        document.setGroupId(groupId);
        document.setText(text);
        document.setTimestamp(Instant.now());
        document.setDelivered(false);
        return mapper.toDto(repository.save(document));
    }

    /**
     * Сохраняет сообщение канала <b>один раз</b> (анти-fan-out): без recipientId и без
     * копий на подписчика. Доставка пропущенного — по offset через {@link #getChannelMissed}.
     */
    @CacheEvict(cacheNames = "channelHistory", key = "#channelId")
    public ChatMessage storeChannelMessage(String senderId, String channelId, String text) {
        // _id назначает MongoDB (ObjectId) — он монотонно растёт во времени, что даёт
        // сортируемый message_id для offset-логики канала (sorted(message_id)).
        ChatMessageDocument document = new ChatMessageDocument();
        document.setSenderId(senderId);
        document.setChannelId(channelId);
        document.setText(text);
        document.setTimestamp(Instant.now());
        document.setDelivered(true);
        return mapper.toDto(repository.save(document));
    }

    /**
     * Домашняя страница пользователя: пропущенные личные и групповые сообщения (по recipient)
     * плюс пропущенное по каналам (по offset read-pointer). Каналы пользователя берутся из
     * Groups &amp; Channels. Все выданные сообщения помечаются доставленными / offset продвигается.
     */
    public List<ChatMessage> getHomepage(String userId) {
        List<ChatMessage> result = new ArrayList<>();

        // Личные и групповые копии — по recipient, помечаем доставленными.
        List<ChatMessageDocument> directMissed =
                repository.findByRecipientIdAndDeliveredFalseOrderByTimestampAsc(userId);
        directMissed.forEach(message -> message.setDelivered(true));
        repository.saveAll(directMissed);
        directMissed.stream().map(mapper::toDto).forEach(result::add);

        // Каналы пользователя — пропущенное по offset (read-pointer продвигается внутри).
        // Деградируем мягко: недоступность Groups & Channels не должна ломать всю выдачу.
        try {
            for (String channelId : groupsChannelsClient.getUserChannelIds(userId)) {
                result.addAll(getChannelMissed(userId, channelId));
            }
        } catch (RuntimeException ex) {
            log.log(System.Logger.Level.WARNING,
                    "Channels skipped in homepage for user {0}: {1}", userId, ex.toString());
        }

        return result;
    }

    /**
     * Пропущенные сообщения канала по offset пользователя; продвигает read-pointer
     * на последнее выданное сообщение.
     */
    public List<ChatMessage> getChannelMissed(String userId, String channelId) {
        ReadPointerDocument pointer = readPointerRepository.findByUserIdAndChannelId(userId, channelId)
                .orElseGet(() -> newPointer(userId, channelId));

        List<ChatMessageDocument> missed = pointer.getLastReadMessageId() == null
                ? repository.findByChannelIdOrderByIdAsc(channelId)
                : repository.findByChannelIdAndIdGreaterThanOrderByIdAsc(channelId, pointer.getLastReadMessageId());

        if (!missed.isEmpty()) {
            pointer.setLastReadMessageId(missed.get(missed.size() - 1).getId());
            readPointerRepository.save(pointer);
        }
        return missed.stream().map(mapper::toDto).toList();
    }

    /** Полная история канала. Кэшируется — частый read-only запрос, инвалидируется при публикации. */
    @Cacheable(cacheNames = "channelHistory", key = "#channelId")
    public List<ChatMessage> getChannelHistory(String channelId) {
        return repository.findByChannelIdOrderByIdAsc(channelId).stream().map(mapper::toDto).toList();
    }

    /** Продвигает offset прочитанного пользователем в канале (при live-доставке/чтении). */
    public void updateReadPointer(String userId, String channelId, String lastReadMessageId) {
        ReadPointerDocument pointer = readPointerRepository.findByUserIdAndChannelId(userId, channelId)
                .orElseGet(() -> newPointer(userId, channelId));
        pointer.setLastReadMessageId(lastReadMessageId);
        readPointerRepository.save(pointer);
    }

    private ReadPointerDocument newPointer(String userId, String channelId) {
        ReadPointerDocument pointer = new ReadPointerDocument();
        pointer.setUserId(userId);
        pointer.setChannelId(channelId);
        return pointer;
    }
}

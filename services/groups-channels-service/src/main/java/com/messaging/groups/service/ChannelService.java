package com.messaging.groups.service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.messaging.common.web.ResourceNotFoundException;
import com.messaging.groups.api.model.Channel;
import com.messaging.groups.api.model.ChannelSubscription;
import com.messaging.groups.api.model.CreateChannelRequest;
import com.messaging.groups.domain.ChannelDocument;
import com.messaging.groups.domain.ChannelSubscriberDocument;
import com.messaging.groups.mapper.ChannelMapper;
import com.messaging.groups.repository.ChannelRepository;
import com.messaging.groups.repository.ChannelSubscriberRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ChannelService {

    private final ChannelRepository channelRepository;
    private final ChannelSubscriberRepository subscriberRepository;
    private final ChannelMapper mapper;

    /** Создаёт канал, генерирует channel_url и подписывает владельца. */
    public Channel createChannel(CreateChannelRequest request) {
        ChannelDocument channel = new ChannelDocument();
        channel.setId(UUID.randomUUID().toString());
        channel.setName(request.getName());
        channel.setOwnerId(request.getOwnerId());
        channel.setChannelUrl(generateChannelUrl(request.getName()));
        channel.setTimestamp(Instant.now());
        ChannelDocument saved = channelRepository.save(channel);

        subscribe(saved.getId(), request.getOwnerId());
        return mapper.toDto(saved);
    }

    /** Подписывает пользователя на канал (идемпотентно). */
    public ChannelSubscription joinChannel(String channelId, String userId) {
        requireChannel(channelId);
        subscribe(channelId, userId);
        return new ChannelSubscription().channelId(channelId).userId(userId);
    }

    /** Идентификаторы подписчиков канала. */
    public List<String> getChannelSubscribers(String channelId) {
        requireChannel(channelId);
        return subscriberRepository.findByChannelId(channelId).stream()
                .map(ChannelSubscriberDocument::getUserId)
                .toList();
    }

    /** Каналы пользователя (для домашней страницы). */
    public List<Channel> getUserChannels(String userId) {
        return subscriberRepository.findByUserId(userId).stream()
                .map(ChannelSubscriberDocument::getChannelId)
                .distinct()
                .map(channelRepository::findById)
                .flatMap(java.util.Optional::stream)
                .map(mapper::toDto)
                .toList();
    }

    private void subscribe(String channelId, String userId) {
        if (subscriberRepository.existsByChannelIdAndUserId(channelId, userId)) {
            return;
        }
        ChannelSubscriberDocument subscriber = new ChannelSubscriberDocument();
        subscriber.setChannelId(channelId);
        subscriber.setUserId(userId);
        subscriberRepository.save(subscriber);
    }

    private void requireChannel(String channelId) {
        if (!channelRepository.existsById(channelId)) {
            throw new ResourceNotFoundException("Channel not found: " + channelId);
        }
    }

    private String generateChannelUrl(String name) {
        String slug = name.toLowerCase(Locale.ROOT).trim().replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (slug.isEmpty()) {
            slug = "channel";
        }
        return slug + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
}

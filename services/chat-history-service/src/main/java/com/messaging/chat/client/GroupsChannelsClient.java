package com.messaging.chat.client;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * REST-клиент к Groups &amp; Channels Service. Нужен getHomepage, чтобы узнать каналы
 * пользователя и собрать по ним пропущенное по offset.
 */
@Component
public class GroupsChannelsClient {

    private final RestClient restClient;

    public GroupsChannelsClient(RestClient.Builder builder, GroupsChannelsClientProperties properties) {
        this.restClient = builder.baseUrl(properties.baseUrl()).build();
    }

    /** Идентификаторы каналов пользователя. */
    public List<String> getUserChannelIds(String userId) {
        UserGroupsAndChannels response = restClient.get()
                .uri("/api/users/{userId}/groups-channels", userId)
                .retrieve()
                .body(UserGroupsAndChannels.class);
        if (response == null || response.channels() == null) {
            return List.of();
        }
        return response.channels().stream().map(ChannelRef::channelId).toList();
    }

    private record UserGroupsAndChannels(List<ChannelRef> channels) {
    }

    private record ChannelRef(String channelId) {
    }
}

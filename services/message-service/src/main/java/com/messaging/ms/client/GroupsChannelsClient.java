package com.messaging.ms.client;

import java.util.List;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** REST-клиент к Groups &amp; Channels Service (состав групп, подписчики каналов). */
@Component
public class GroupsChannelsClient implements Directory {

    private static final ParameterizedTypeReference<List<String>> STRING_LIST =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;

    public GroupsChannelsClient(RestClient.Builder builder, GroupsChannelsClientProperties properties) {
        this.restClient = builder.baseUrl(properties.baseUrl()).build();
    }

    /** Идентификаторы участников группы. */
    public List<String> getGroupUsers(String groupId) {
        return restClient.get()
                .uri("/api/groups/{groupId}/users", groupId)
                .retrieve()
                .body(STRING_LIST);
    }

    /** Идентификаторы подписчиков канала. */
    public List<String> getChannelSubscribers(String channelId) {
        return restClient.get()
                .uri("/api/channels/{channelId}/subscribers", channelId)
                .retrieve()
                .body(STRING_LIST);
    }
}

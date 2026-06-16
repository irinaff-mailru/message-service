package com.messaging.groups.web;

import java.util.List;
import java.util.Optional;

import com.messaging.groups.api.ChannelsApi;
import com.messaging.groups.api.GroupsApi;
import com.messaging.groups.api.UsersApi;
import com.messaging.groups.api.model.Channel;
import com.messaging.groups.api.model.ChannelSubscription;
import com.messaging.groups.api.model.CreateChannelRequest;
import com.messaging.groups.api.model.CreateGroupRequest;
import com.messaging.groups.api.model.Group;
import com.messaging.groups.api.model.JoinChannelRequest;
import com.messaging.groups.api.model.UserGroupsAndChannels;
import com.messaging.groups.service.ChannelService;
import com.messaging.groups.service.GroupService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.NativeWebRequest;

@RestController
@RequiredArgsConstructor
public class GroupsChannelsController implements GroupsApi, ChannelsApi, UsersApi {

    private final GroupService groupService;
    private final ChannelService channelService;

    /** Разрешает конфликт одинаковых default-методов из трёх сгенерированных интерфейсов. */
    @Override
    public Optional<NativeWebRequest> getRequest() {
        return Optional.empty();
    }

    @Override
    public ResponseEntity<Group> createGroup(CreateGroupRequest createGroupRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(groupService.createGroup(createGroupRequest));
    }

    @Override
    public ResponseEntity<List<String>> getGroupUsers(String groupId) {
        return ResponseEntity.ok(groupService.getGroupUsers(groupId));
    }

    @Override
    public ResponseEntity<Channel> createChannel(CreateChannelRequest createChannelRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(channelService.createChannel(createChannelRequest));
    }

    @Override
    public ResponseEntity<ChannelSubscription> joinChannel(String channelId, JoinChannelRequest joinChannelRequest) {
        return ResponseEntity.ok(channelService.joinChannel(channelId, joinChannelRequest.getUserId()));
    }

    @Override
    public ResponseEntity<List<String>> getChannelSubscribers(String channelId) {
        return ResponseEntity.ok(channelService.getChannelSubscribers(channelId));
    }

    @Override
    public ResponseEntity<UserGroupsAndChannels> getUserGroupsAndChannels(String userId) {
        UserGroupsAndChannels body = new UserGroupsAndChannels()
                .userId(userId)
                .groups(groupService.getUserGroups(userId))
                .channels(channelService.getUserChannels(userId));
        return ResponseEntity.ok(body);
    }
}

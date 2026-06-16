package com.messaging.ms.client.grpc;

import java.util.List;

import com.messaging.grpc.groups.ChannelRequest;
import com.messaging.grpc.groups.GroupRequest;
import com.messaging.grpc.groups.GroupsChannelsGrpcServiceGrpc;
import com.messaging.ms.client.Directory;

import io.grpc.Channel;

/** gRPC-реализация {@link Directory} (Groups &amp; Channels). */
public class GrpcDirectory implements Directory {

    private final GroupsChannelsGrpcServiceGrpc.GroupsChannelsGrpcServiceBlockingStub stub;

    public GrpcDirectory(Channel channel) {
        this.stub = GroupsChannelsGrpcServiceGrpc.newBlockingStub(channel);
    }

    @Override
    public List<String> getGroupUsers(String groupId) {
        return stub.getGroupUsers(GroupRequest.newBuilder().setGroupId(groupId).build()).getUserIdsList();
    }

    @Override
    public List<String> getChannelSubscribers(String channelId) {
        return stub.getChannelSubscribers(ChannelRequest.newBuilder().setChannelId(channelId).build())
                .getUserIdsList();
    }
}

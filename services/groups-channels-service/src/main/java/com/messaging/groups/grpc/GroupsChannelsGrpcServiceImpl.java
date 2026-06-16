package com.messaging.groups.grpc;

import com.messaging.groups.service.ChannelService;
import com.messaging.groups.service.GroupService;
import com.messaging.grpc.groups.ChannelRequest;
import com.messaging.grpc.groups.GroupRequest;
import com.messaging.grpc.groups.GroupsChannelsGrpcServiceGrpc;
import com.messaging.grpc.groups.UserList;

import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * gRPC-фасад Groups &amp; Channels (рядом с REST). Делегирует в {@link GroupService}/{@link ChannelService}.
 */
@Component
@RequiredArgsConstructor
public class GroupsChannelsGrpcServiceImpl extends GroupsChannelsGrpcServiceGrpc.GroupsChannelsGrpcServiceImplBase {

    private final GroupService groupService;
    private final ChannelService channelService;

    @Override
    public void getGroupUsers(GroupRequest request, StreamObserver<UserList> responseObserver) {
        responseObserver.onNext(UserList.newBuilder()
                .addAllUserIds(groupService.getGroupUsers(request.getGroupId()))
                .build());
        responseObserver.onCompleted();
    }

    @Override
    public void getChannelSubscribers(ChannelRequest request, StreamObserver<UserList> responseObserver) {
        responseObserver.onNext(UserList.newBuilder()
                .addAllUserIds(channelService.getChannelSubscribers(request.getChannelId()))
                .build());
        responseObserver.onCompleted();
    }
}

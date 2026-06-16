package com.messaging.groups.grpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import com.messaging.groups.service.ChannelService;
import com.messaging.groups.service.GroupService;
import com.messaging.grpc.groups.ChannelRequest;
import com.messaging.grpc.groups.GroupRequest;
import com.messaging.grpc.groups.UserList;

import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GroupsChannelsGrpcServiceImplTest {

    @Mock
    private GroupService groupService;
    @Mock
    private ChannelService channelService;
    @InjectMocks
    private GroupsChannelsGrpcServiceImpl grpcService;

    @Test
    void getGroupUsersReturnsMembers() {
        when(groupService.getGroupUsers("g1")).thenReturn(List.of("alice", "bob"));
        CapturingObserver<UserList> observer = new CapturingObserver<>();

        grpcService.getGroupUsers(GroupRequest.newBuilder().setGroupId("g1").build(), observer);

        assertThat(observer.value().getUserIdsList()).containsExactly("alice", "bob");
    }

    @Test
    void getChannelSubscribersReturnsSubscribers() {
        when(channelService.getChannelSubscribers("c1")).thenReturn(List.of("alice", "carol"));
        CapturingObserver<UserList> observer = new CapturingObserver<>();

        grpcService.getChannelSubscribers(ChannelRequest.newBuilder().setChannelId("c1").build(), observer);

        assertThat(observer.value().getUserIdsList()).containsExactly("alice", "carol");
    }

    private static final class CapturingObserver<T> implements StreamObserver<T> {
        private final List<T> values = new ArrayList<>();

        @Override
        public void onNext(T value) {
            values.add(value);
        }

        @Override
        public void onError(Throwable t) {
            throw new AssertionError(t);
        }

        @Override
        public void onCompleted() {
        }

        T value() {
            return values.get(0);
        }
    }
}

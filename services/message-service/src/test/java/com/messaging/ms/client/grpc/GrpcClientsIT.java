package com.messaging.ms.client.grpc;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import com.messaging.grpc.chat.ChatHistoryGrpcServiceGrpc;
import com.messaging.grpc.chat.ChatMessage;
import com.messaging.grpc.chat.StoreChannelMessageRequest;
import com.messaging.grpc.chat.StoreMessageRequest;
import com.messaging.grpc.chat.UpdateReadPointerRequest;
import com.messaging.grpc.chat.UpdateReadPointerResponse;
import com.messaging.grpc.connection.ConnectionManagerServiceGrpc;
import com.messaging.grpc.connection.LookupRequest;
import com.messaging.grpc.connection.LookupResponse;
import com.messaging.grpc.groups.ChannelRequest;
import com.messaging.grpc.groups.GroupRequest;
import com.messaging.grpc.groups.GroupsChannelsGrpcServiceGrpc;
import com.messaging.grpc.groups.UserList;
import com.messaging.ms.kafka.MessageEnvelope;

import io.grpc.Grpc;
import io.grpc.InsecureChannelCredentials;
import io.grpc.InsecureServerCredentials;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * gRPC-клиенты Message Service против реального Netty-сервера с фейковыми реализациями
 * сервисов — проверяет сериализацию запросов/ответов и маппинг в доменные типы.
 */
class GrpcClientsIT {

    private static Server server;
    private static ManagedChannel channel;

    @BeforeAll
    static void startServer() throws IOException {
        server = Grpc.newServerBuilderForPort(0, InsecureServerCredentials.create())
                .addService(new FakeConnectionManager())
                .addService(new FakeChatHistory())
                .addService(new FakeGroupsChannels())
                .build()
                .start();
        channel = Grpc.newChannelBuilder("localhost:" + server.getPort(), InsecureChannelCredentials.create())
                .build();
    }

    @AfterAll
    static void stopServer() {
        channel.shutdownNow();
        server.shutdownNow();
    }

    @Test
    void peerLookupMapsOnlineAndOffline() {
        GrpcPeerLookup lookup = new GrpcPeerLookup(channel);
        assertThat(lookup.lookup("bob")).contains("inst-b");
        assertThat(lookup.lookup("ghost")).isEmpty();
    }

    @Test
    void messageStoreRoundTrips() {
        GrpcMessageStore store = new GrpcMessageStore(channel);

        MessageEnvelope personal = store.store("alice", "bob", "hi");
        assertThat(personal.messageId()).isEqualTo("m-personal");
        assertThat(personal.recipientId()).isEqualTo("bob");
        assertThat(personal.groupId()).isNull();
        assertThat(personal.timestamp()).isNotNull();

        MessageEnvelope channelMsg = store.storeChannelMessage("alice", "c1", "news");
        assertThat(channelMsg.channelId()).isEqualTo("c1");
        assertThat(channelMsg.recipientId()).isNull();

        // не бросает — read-pointer обновлён
        store.advanceReadPointer("bob", "c1", "m-personal");
    }

    @Test
    void directoryReturnsMembersAndSubscribers() {
        GrpcDirectory directory = new GrpcDirectory(channel);
        assertThat(directory.getGroupUsers("g1")).containsExactly("alice", "bob");
        assertThat(directory.getChannelSubscribers("c1")).containsExactly("alice", "carol");
    }

    private static final class FakeConnectionManager
            extends ConnectionManagerServiceGrpc.ConnectionManagerServiceImplBase {
        @Override
        public void lookup(LookupRequest request, StreamObserver<LookupResponse> observer) {
            LookupResponse.Builder b = LookupResponse.newBuilder();
            if ("bob".equals(request.getUserId())) {
                b.setOnline(true).setInstanceId("inst-b");
            } else {
                b.setOnline(false);
            }
            observer.onNext(b.build());
            observer.onCompleted();
        }
    }

    private static final class FakeChatHistory
            extends ChatHistoryGrpcServiceGrpc.ChatHistoryGrpcServiceImplBase {
        @Override
        public void storeMessage(StoreMessageRequest request, StreamObserver<ChatMessage> observer) {
            observer.onNext(ChatMessage.newBuilder()
                    .setMessageId("m-personal").setSenderId(request.getSenderId())
                    .setRecipientId(request.getRecipientId()).setGroupId(request.getGroupId())
                    .setText(request.getText()).setTimestamp("2026-06-16T00:00:00Z").build());
            observer.onCompleted();
        }

        @Override
        public void storeChannelMessage(StoreChannelMessageRequest request, StreamObserver<ChatMessage> observer) {
            observer.onNext(ChatMessage.newBuilder()
                    .setMessageId("m-channel").setSenderId(request.getSenderId())
                    .setChannelId(request.getChannelId()).setText(request.getText())
                    .setTimestamp("2026-06-16T00:00:00Z").build());
            observer.onCompleted();
        }

        @Override
        public void updateReadPointer(UpdateReadPointerRequest request,
                                      StreamObserver<UpdateReadPointerResponse> observer) {
            observer.onNext(UpdateReadPointerResponse.getDefaultInstance());
            observer.onCompleted();
        }
    }

    private static final class FakeGroupsChannels
            extends GroupsChannelsGrpcServiceGrpc.GroupsChannelsGrpcServiceImplBase {
        @Override
        public void getGroupUsers(GroupRequest request, StreamObserver<UserList> observer) {
            observer.onNext(UserList.newBuilder().addAllUserIds(List.of("alice", "bob")).build());
            observer.onCompleted();
        }

        @Override
        public void getChannelSubscribers(ChannelRequest request, StreamObserver<UserList> observer) {
            observer.onNext(UserList.newBuilder().addAllUserIds(List.of("alice", "carol")).build());
            observer.onCompleted();
        }
    }
}

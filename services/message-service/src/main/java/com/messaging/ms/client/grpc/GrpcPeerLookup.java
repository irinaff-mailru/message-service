package com.messaging.ms.client.grpc;

import java.util.Optional;

import com.messaging.grpc.connection.ConnectionManagerServiceGrpc;
import com.messaging.grpc.connection.LookupRequest;
import com.messaging.grpc.connection.LookupResponse;
import com.messaging.ms.client.PeerLookup;

import io.grpc.Channel;

/** gRPC-реализация {@link PeerLookup} (Connection Manager). */
public class GrpcPeerLookup implements PeerLookup {

    private final ConnectionManagerServiceGrpc.ConnectionManagerServiceBlockingStub stub;

    public GrpcPeerLookup(Channel channel) {
        this.stub = ConnectionManagerServiceGrpc.newBlockingStub(channel);
    }

    @Override
    public Optional<String> lookup(String userId) {
        LookupResponse response = stub.lookup(LookupRequest.newBuilder().setUserId(userId).build());
        return response.getOnline() ? Optional.of(response.getInstanceId()) : Optional.empty();
    }
}

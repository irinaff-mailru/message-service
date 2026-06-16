package com.messaging.connection.grpc;

import com.messaging.connection.service.ConnectionRegistryService;
import com.messaging.grpc.connection.ConnectionManagerServiceGrpc;
import com.messaging.grpc.connection.LookupRequest;
import com.messaging.grpc.connection.LookupResponse;

import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * gRPC-фасад Connection Manager (рядом с REST). Делегирует в тот же
 * {@link ConnectionRegistryService}, что и REST-контроллер.
 */
@Component
@RequiredArgsConstructor
public class ConnectionManagerGrpcService extends ConnectionManagerServiceGrpc.ConnectionManagerServiceImplBase {

    private final ConnectionRegistryService registryService;

    @Override
    public void lookup(LookupRequest request, StreamObserver<LookupResponse> responseObserver) {
        LookupResponse.Builder response = LookupResponse.newBuilder();
        registryService.lookup(request.getUserId())
                .ifPresentOrElse(
                        instanceId -> response.setOnline(true).setInstanceId(instanceId),
                        () -> response.setOnline(false));
        responseObserver.onNext(response.build());
        responseObserver.onCompleted();
    }
}

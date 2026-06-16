package com.messaging.connection.grpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.messaging.connection.service.ConnectionRegistryService;
import com.messaging.grpc.connection.LookupRequest;
import com.messaging.grpc.connection.LookupResponse;

import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ConnectionManagerGrpcServiceTest {

    @Mock
    private ConnectionRegistryService registryService;
    @InjectMocks
    private ConnectionManagerGrpcService grpcService;

    @Test
    void onlineUserYieldsInstanceId() {
        when(registryService.lookup("bob")).thenReturn(Optional.of("inst-b"));
        CapturingObserver<LookupResponse> observer = new CapturingObserver<>();

        grpcService.lookup(LookupRequest.newBuilder().setUserId("bob").build(), observer);

        assertThat(observer.value().getOnline()).isTrue();
        assertThat(observer.value().getInstanceId()).isEqualTo("inst-b");
        assertThat(observer.completed).isTrue();
    }

    @Test
    void offlineUserYieldsNotOnline() {
        when(registryService.lookup("ghost")).thenReturn(Optional.empty());
        CapturingObserver<LookupResponse> observer = new CapturingObserver<>();

        grpcService.lookup(LookupRequest.newBuilder().setUserId("ghost").build(), observer);

        assertThat(observer.value().getOnline()).isFalse();
        assertThat(observer.value().getInstanceId()).isEmpty();
    }

    private static final class CapturingObserver<T> implements StreamObserver<T> {
        private final List<T> values = new ArrayList<>();
        private boolean completed;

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
            completed = true;
        }

        T value() {
            return values.get(0);
        }
    }
}

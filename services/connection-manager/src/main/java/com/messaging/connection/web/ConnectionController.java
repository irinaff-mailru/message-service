package com.messaging.connection.web;

import com.messaging.common.web.ResourceNotFoundException;
import com.messaging.connection.api.ConnectionsApi;
import com.messaging.connection.api.model.ConnectionInfo;
import com.messaging.connection.api.model.OnlineStatus;
import com.messaging.connection.api.model.RegisterRequest;
import com.messaging.connection.service.ConnectionRegistryService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ConnectionController implements ConnectionsApi {

    private final ConnectionRegistryService registry;

    @Override
    public ResponseEntity<Void> register(RegisterRequest registerRequest) {
        registry.register(registerRequest.getUserId(), registerRequest.getInstanceId());
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<ConnectionInfo> lookup(String userId) {
        return registry.lookup(userId)
                .map(instanceId -> ResponseEntity.ok(
                        new ConnectionInfo().userId(userId).instanceId(instanceId)))
                .orElseThrow(() -> new ResourceNotFoundException("User offline: " + userId));
    }

    @Override
    public ResponseEntity<Void> unregister(String userId) {
        registry.unregister(userId);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<OnlineStatus> isOnline(String userId) {
        return ResponseEntity.ok(
                new OnlineStatus().userId(userId).online(registry.isOnline(userId)));
    }
}

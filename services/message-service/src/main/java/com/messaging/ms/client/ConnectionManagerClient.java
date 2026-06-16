package com.messaging.ms.client;

import java.util.Map;
import java.util.Optional;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** REST-клиент к Connection Manager (register / unregister / lookup). */
@Component
public class ConnectionManagerClient implements PeerLookup {

    private final RestClient restClient;

    public ConnectionManagerClient(RestClient.Builder builder, ConnectionManagerClientProperties properties) {
        this.restClient = builder.baseUrl(properties.baseUrl()).build();
    }

    public void register(String userId, String instanceId) {
        restClient.post()
                .uri("/api/connections")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("userId", userId, "instanceId", instanceId))
                .retrieve()
                .toBodilessEntity();
    }

    public void unregister(String userId) {
        restClient.delete()
                .uri("/api/connections/{userId}", userId)
                .retrieve()
                .toBodilessEntity();
    }

    /** @return instanceId получателя, если он онлайн (404 = offline -> empty) */
    @Override
    public Optional<String> lookup(String userId) {
        return restClient.get()
                .uri("/api/connections/{userId}", userId)
                .exchange((request, response) -> {
                    if (response.getStatusCode().is2xxSuccessful()) {
                        ConnectionInfoResponse info = response.bodyTo(ConnectionInfoResponse.class);
                        return Optional.ofNullable(info).map(ConnectionInfoResponse::instanceId);
                    }
                    return Optional.empty();
                });
    }

    private record ConnectionInfoResponse(String userId, String instanceId) {
    }
}

package com.messaging.ms.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ConnectionManagerClientTest {

    private MockRestServiceServer server;
    private ConnectionManagerClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new ConnectionManagerClient(builder, new ConnectionManagerClientProperties("http://cm"));
    }

    @Test
    void registerPostsUserAndInstance() {
        server.expect(requestTo("http://cm/api/connections"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.userId").value("u1"))
                .andExpect(jsonPath("$.instanceId").value("ms-a"))
                .andRespond(withNoContent());

        client.register("u1", "ms-a");

        server.verify();
    }

    @Test
    void unregisterDeletesByUserId() {
        server.expect(requestTo("http://cm/api/connections/u1"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());

        client.unregister("u1");

        server.verify();
    }

    @Test
    void lookupReturnsInstanceWhenOnline() {
        server.expect(requestTo("http://cm/api/connections/u1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"userId\":\"u1\",\"instanceId\":\"ms-a\"}",
                        MediaType.APPLICATION_JSON));

        assertThat(client.lookup("u1")).contains("ms-a");
        server.verify();
    }

    @Test
    void lookupReturnsEmptyWhenOffline() {
        server.expect(requestTo("http://cm/api/connections/ghost"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(client.lookup("ghost")).isEmpty();
        server.verify();
    }
}

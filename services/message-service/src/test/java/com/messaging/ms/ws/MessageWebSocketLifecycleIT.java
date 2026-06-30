package com.messaging.ms.ws;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import com.messaging.common.security.JwtService;
import com.messaging.ms.client.ConnectionManagerClient;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

// groups-channels-service (testImplementation) тянет JPA+Liquibase на общий тест-classpath;
// message-service реляционную БД не использует — гасим её autoconfig, иначе DataSource требует URL.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.autoconfigure.exclude="
                + "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.liquibase.LiquibaseAutoConfiguration"
})
class MessageWebSocketLifecycleIT {

    @LocalServerPort
    private int port;

    @MockBean
    private ConnectionManagerClient connectionManagerClient;

    @Autowired
    private JwtService jwtService;

    private String wsUrl(String token) {
        return "ws://localhost:" + port + "/ws?token=" + token;
    }

    @Test
    void registersOnConnectAndUnregistersOnClose() throws Exception {
        String token = jwtService.issueToken("user-1");
        StandardWebSocketClient client = new StandardWebSocketClient();

        WebSocketSession session = client.execute(new TextWebSocketHandler(), wsUrl(token))
                .get(5, TimeUnit.SECONDS);

        verify(connectionManagerClient, timeout(2000)).register(eq("user-1"), anyString());

        session.close();

        verify(connectionManagerClient, timeout(2000)).unregister("user-1");
    }

    @Test
    void rejectsHandshakeWithInvalidToken() {
        StandardWebSocketClient client = new StandardWebSocketClient();

        assertThatThrownBy(() ->
                client.execute(new TextWebSocketHandler(), wsUrl("not-a-valid-token"))
                        .get(5, TimeUnit.SECONDS))
                .isInstanceOf(ExecutionException.class);
    }
}

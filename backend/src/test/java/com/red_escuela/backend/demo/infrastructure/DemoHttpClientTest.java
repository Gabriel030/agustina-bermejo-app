package com.red_escuela.backend.demo.infrastructure;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DemoHttpClientTest {

    private static final String EXPIRED_BODY = "{\"code\":\"TOKEN_EXPIRED\"}";

    private HttpServer server;
    private DemoHttpClient client;
    private final AtomicInteger logins = new AtomicInteger();
    private final List<String> acceptedTokens = new ArrayList<>();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/auth/login", this::login);
        server.createContext("/protected", this::protectedResource);
        server.createContext("/forbidden", exchange -> reply(exchange, 403, "{\"code\":\"FORBIDDEN\"}"));
        server.start();
        client = new DemoHttpClient(server.getAddress().getPort());
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void getRenewsExpiredTokenAndRetriesOnce() {
        acceptedTokens.add("token-2");

        JsonNode response = client.get("admin", "/protected");

        assertThat(response.path("ok").asBoolean()).isTrue();
        assertThat(logins.get()).isEqualTo(2);
    }

    @Test
    void postRenewsExpiredTokenAndRetriesOnce() {
        acceptedTokens.add("token-2");

        JsonNode response = client.post("admin", "/protected", null);

        assertThat(response.path("ok").asBoolean()).isTrue();
        assertThat(logins.get()).isEqualTo(2);
    }

    @Test
    void validTokenIsReusedWithoutNewLogin() {
        acceptedTokens.add("token-1");

        client.get("admin", "/protected");
        client.get("admin", "/protected");

        assertThat(logins.get()).isEqualTo(1);
    }

    @Test
    void secondExpiredResponseFailsWithDescribedError() {
        assertThatThrownBy(() -> client.get("admin", "/protected"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("401")
                .hasMessageContaining("TOKEN_EXPIRED");
        assertThat(logins.get()).isEqualTo(2);
    }

    @Test
    void otherClientErrorsAreNotRetried() {
        assertThatThrownBy(() -> client.get("admin", "/forbidden"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("403");
        assertThat(logins.get()).isEqualTo(1);
    }

    @Test
    void tryPostRenewsExpiredTokenAndRetriesOnce() {
        acceptedTokens.add("token-2");

        DemoHttpClient.Outcome outcome = client.tryPost("admin", "/protected", null);

        assertThat(outcome.succeeded()).isTrue();
        assertThat(logins.get()).isEqualTo(2);
    }

    private void login(HttpExchange exchange) throws IOException {
        int attempt = logins.incrementAndGet();
        reply(exchange, 200, "{\"accessToken\":\"token-" + attempt + "\"}");
    }

    private void protectedResource(HttpExchange exchange) throws IOException {
        String authorization = exchange.getRequestHeaders().getFirst("Authorization");
        boolean accepted = acceptedTokens.stream().anyMatch(token -> ("Bearer " + token).equals(authorization));
        if (accepted) {
            reply(exchange, 200, "{\"ok\":true}");
            return;
        }
        reply(exchange, 401, EXPIRED_BODY);
    }

    private void reply(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}

package com.red_escuela.backend.platform.infrastructure;

import com.red_escuela.backend.platform.domain.DesiredFeatureChange;
import com.red_escuela.backend.platform.domain.InstituteHeartbeat;
import com.red_escuela.backend.platform.domain.InstituteHeartbeatReply;
import com.red_escuela.backend.platform.domain.ReportedModule;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PanelHeartbeatClientTest {

    private static final InstituteHeartbeat HEARTBEAT = new InstituteHeartbeat("2026.12.1", List.of(new ReportedModule("BILLING", true, "FULL", 3)), List.of());

    private HttpServer server;
    private final AtomicReference<String> receivedCredential = new AtomicReference<>();
    private final AtomicReference<String> receivedBody = new AtomicReference<>();
    private final AtomicReference<String> receivedPath = new AtomicReference<>();
    private volatile int status = 200;
    private volatile String responseBody = "{\"pollIntervalSeconds\":120,\"desired\":[{\"changeId\":7,\"code\":\"ANALYTICS\",\"enabled\":false,\"reason\":\"Mantenimiento\"}]}";

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            receivedPath.set(exchange.getRequestURI().getPath());
            receivedCredential.set(exchange.getRequestHeaders().getFirst("X-Institute-Credential"));
            receivedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            if (bytes.length > 0) {
                exchange.getResponseBody().write(bytes);
            }
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void sendsTheCredentialHeaderAndTheReportAndReadsTheReply() {
        PanelHeartbeatClient client = new PanelHeartbeatClient("http://127.0.0.1:" + server.getAddress().getPort() + "/", "ic_secret", 1000, 2000);

        InstituteHeartbeatReply reply = client.send(HEARTBEAT);

        assertThat(reply.pollIntervalSeconds()).isEqualTo(120);
        assertThat(reply.desired()).containsExactly(new DesiredFeatureChange(7L, "ANALYTICS", false, "Mantenimiento"));
        assertThat(receivedPath.get()).isEqualTo("/platform-sync/heartbeat");
        assertThat(receivedCredential.get()).isEqualTo("ic_secret");
        assertThat(receivedBody.get()).contains("\"appVersion\":\"2026.12.1\"").contains("\"code\":\"BILLING\"").contains("\"mode\":\"FULL\"");
    }

    @Test
    void aRejectedCredentialRaisesAnErrorInsteadOfReturningAReply() {
        status = 401;
        responseBody = "";
        PanelHeartbeatClient client = new PanelHeartbeatClient("http://127.0.0.1:" + server.getAddress().getPort(), "ic_secret", 1000, 2000);

        assertThatThrownBy(() -> client.send(HEARTBEAT)).isInstanceOf(RestClientException.class);
    }

    @Test
    void anUnreachablePanelRaisesAnError() {
        int closedPort = server.getAddress().getPort();
        server.stop(0);
        PanelHeartbeatClient client = new PanelHeartbeatClient("http://127.0.0.1:" + closedPort, "ic_secret", 500, 500);

        assertThatThrownBy(() -> client.send(HEARTBEAT)).isInstanceOf(RestClientException.class);
    }

    @Test
    void aReplyWithoutDesiredChangesIsAnEmptyList() {
        responseBody = "{\"pollIntervalSeconds\":120}";
        PanelHeartbeatClient client = new PanelHeartbeatClient("http://127.0.0.1:" + server.getAddress().getPort(), "ic_secret", 1000, 2000);

        assertThat(client.send(HEARTBEAT).desired()).isEmpty();
    }

    @Test
    void anEmptyReplyBodyIsAnError() {
        responseBody = "";
        PanelHeartbeatClient client = new PanelHeartbeatClient("http://127.0.0.1:" + server.getAddress().getPort(), "ic_secret", 1000, 2000);

        assertThatThrownBy(() -> client.send(HEARTBEAT)).isInstanceOf(RuntimeException.class);
    }

    @Test
    void missingUrlOrCredentialFailsAtStartup() {
        assertThatThrownBy(() -> new PanelHeartbeatClient("", "ic_secret", 1000, 1000)).isInstanceOf(IllegalStateException.class).hasMessageContaining("url");
        assertThatThrownBy(() -> new PanelHeartbeatClient("https://panel.example.org", " ", 1000, 1000)).isInstanceOf(IllegalStateException.class).hasMessageContaining("credential");
    }

    @Test
    void plainHttpToARemoteHostIsRefusedBecauseTheCredentialTravelsInEveryRequest() {
        assertThatThrownBy(() -> new PanelHeartbeatClient("http://panel.example.org", "ic_secret", 1000, 1000))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("https");
        assertThat(new PanelHeartbeatClient("https://panel.example.org", "ic_secret", 1000, 1000)).isNotNull();
    }

    @Test
    void plainHttpToATailnetAddressIsAcceptedBecauseWireGuardAlreadyEncryptsThatHop() {
        assertThat(new PanelHeartbeatClient("http://100.120.176.45:8081", "ic_secret", 1000, 1000)).isNotNull();
        assertThat(new PanelHeartbeatClient("http://100.64.0.1", "ic_secret", 1000, 1000)).isNotNull();
        assertThat(new PanelHeartbeatClient("http://100.127.255.254", "ic_secret", 1000, 1000)).isNotNull();
    }

    @Test
    void plainHttpJustOutsideTheTailnetRangeOrByNameIsRefused() {
        assertThatThrownBy(() -> new PanelHeartbeatClient("http://100.63.255.255", "ic_secret", 1000, 1000)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new PanelHeartbeatClient("http://100.128.0.1", "ic_secret", 1000, 1000)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new PanelHeartbeatClient("http://192.168.1.10", "ic_secret", 1000, 1000)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new PanelHeartbeatClient("http://panel.tail1234.ts.net", "ic_secret", 1000, 1000)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new PanelHeartbeatClient("http://100.120.176.256", "ic_secret", 1000, 1000)).isInstanceOf(IllegalStateException.class);
    }
}

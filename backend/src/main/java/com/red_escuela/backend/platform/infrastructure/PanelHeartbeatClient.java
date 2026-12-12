package com.red_escuela.backend.platform.infrastructure;

import com.red_escuela.backend.platform.domain.InstituteHeartbeat;
import com.red_escuela.backend.platform.domain.InstituteHeartbeatReply;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Set;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class PanelHeartbeatClient {

    private static final String HEARTBEAT_PATH = "/platform-sync/heartbeat";
    private static final String CREDENTIAL_HEADER = "X-Institute-Credential";
    private static final Set<String> LOCAL_HOSTS = Set.of("localhost", "127.0.0.1", "::1", "[::1]");

    private final RestClient restClient;

    public PanelHeartbeatClient(
            @Value("${app.platform.panel-client.url:}") String url,
            @Value("${app.platform.panel-client.credential:}") String credential,
            @Value("${app.platform.panel-client.connect-timeout-ms:3000}") long connectTimeoutMs,
            @Value("${app.platform.panel-client.read-timeout-ms:10000}") long readTimeoutMs) {
        if (credential == null || credential.isBlank()) {
            throw new IllegalStateException("Falta app.platform.panel-client.credential para sincronizar con el panel central");
        }
        URI panelUri = requireSecurePanelUri(url);
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofMillis(connectTimeoutMs)).build());
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        this.restClient = RestClient.builder()
                .baseUrl(panelUri.toString().replaceAll("/+$", ""))
                .requestFactory(requestFactory)
                .defaultHeader(CREDENTIAL_HEADER, credential.strip())
                .build();
    }

    public InstituteHeartbeatReply send(InstituteHeartbeat heartbeat) {
        InstituteHeartbeatReply reply = restClient.post()
                .uri(HEARTBEAT_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(heartbeat)
                .retrieve()
                .body(InstituteHeartbeatReply.class);
        if (reply == null) {
            throw new IllegalStateException("El panel central respondió sin cuerpo");
        }
        return reply;
    }

    private static URI requireSecurePanelUri(String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalStateException("Falta app.platform.panel-client.url para sincronizar con el panel central");
        }
        URI uri = URI.create(url.strip());
        boolean secure = "https".equalsIgnoreCase(uri.getScheme());
        boolean localHttp = "http".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && LOCAL_HOSTS.contains(uri.getHost().toLowerCase());
        if (!secure && !localHttp) {
            throw new IllegalStateException("app.platform.panel-client.url debe ser https (la credencial viaja en cada pedido)");
        }
        return uri;
    }
}

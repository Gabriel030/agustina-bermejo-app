package com.red_escuela.backend.platform.infrastructure;

import com.fasterxml.jackson.annotation.JsonRawValue;
import com.red_escuela.backend.platform.domain.InstituteHeartbeat;
import com.red_escuela.backend.platform.domain.InstituteHeartbeatReply;
import com.red_escuela.backend.platform.domain.OutboundDeliveryReply;
import com.red_escuela.backend.platform.domain.OutboundMessage;
import com.red_escuela.backend.platform.domain.OutboxBatch;
import com.red_escuela.backend.platform.model.PanelUploadReply;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class PanelHeartbeatClient {

    private static final String HEARTBEAT_PATH = "/platform-sync/heartbeat";
    private static final String MESSAGES_PATH = "/platform-sync/messages";
    private static final String CREDENTIAL_HEADER = "X-Institute-Credential";
    private static final Pattern IPV4_LITERAL = Pattern.compile("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$");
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

    public OutboundDeliveryReply sendMessages(OutboxBatch batch) {
        OutboundDeliveryReply reply = restClient.post()
                .uri(MESSAGES_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(new OutboundMessagesRequest(batch.messages().stream().map(OutboundMessageRequest::of).toList()))
                .retrieve()
                .body(OutboundDeliveryReply.class);
        if (reply == null) {
            throw new IllegalStateException("El panel central respondió sin cuerpo");
        }
        return reply;
    }

    public PanelUploadReply putBinary(String path, String contentType, Map<String, String> extraHeaders, byte[] content) {
        return restClient.put()
                .uri(path)
                .contentType(MediaType.parseMediaType(contentType))
                .headers(headers -> extraHeaders.forEach(headers::set))
                .body(content)
                .exchange((request, response) -> new PanelUploadReply(response.getStatusCode().value(), retryAfterOf(response.getHeaders())));
    }

    private static Duration retryAfterOf(HttpHeaders headers) {
        String retryAfter = headers.getFirst(HttpHeaders.RETRY_AFTER);
        if (retryAfter == null) {
            return Duration.ZERO;
        }
        try {
            return Duration.ofSeconds(Math.max(0L, Long.parseLong(retryAfter.strip())));
        } catch (NumberFormatException notSeconds) {
            return Duration.ZERO;
        }
    }

    private record OutboundMessagesRequest(List<OutboundMessageRequest> messages) {
    }

    private record OutboundMessageRequest(UUID messageId, String type, int schemaVersion, LocalDateTime createdAt, @JsonRawValue String payload) {

        static OutboundMessageRequest of(OutboundMessage message) {
            return new OutboundMessageRequest(message.messageId(), message.type(), message.schemaVersion(), message.createdAt(), message.payloadJson());
        }
    }

    private static URI requireSecurePanelUri(String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalStateException("Falta app.platform.panel-client.url para sincronizar con el panel central");
        }
        URI uri = URI.create(url.strip());
        boolean secure = "https".equalsIgnoreCase(uri.getScheme());
        boolean plainHttp = "http".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null;
        boolean localHttp = plainHttp && LOCAL_HOSTS.contains(uri.getHost().toLowerCase());
        boolean tailnetHttp = plainHttp && isTailnetAddress(uri.getHost());
        if (!secure && !localHttp && !tailnetHttp) {
            throw new IllegalStateException("app.platform.panel-client.url debe ser https, o http hacia una IP de la tailnet (100.64.0.0/10): la credencial viaja en cada pedido");
        }
        return uri;
    }

    private static boolean isTailnetAddress(String host) {
        Matcher octets = IPV4_LITERAL.matcher(host);
        if (!octets.matches()) {
            return false;
        }
        boolean validOctets = IntStream.rangeClosed(1, 4).allMatch(group -> Integer.parseInt(octets.group(group)) <= 255);
        int first = Integer.parseInt(octets.group(1));
        int second = Integer.parseInt(octets.group(2));
        return validOctets && first == 100 && second >= 64 && second <= 127;
    }
}

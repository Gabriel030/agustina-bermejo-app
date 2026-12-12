package com.red_escuela.backend.notification.delivery.infrastructure;

import com.red_escuela.backend.notification.delivery.domain.EmailDeliveryEvent;
import com.red_escuela.backend.notification.delivery.domain.EmailDeliveryEventType;
import com.red_escuela.backend.notification.delivery.specialist.EmailDeliveryEventFeed;
import com.red_escuela.backend.shared.mail.TransactionalEmailDeliveryException;
import com.red_escuela.backend.shared.mail.TransactionalEmailRejectedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
@ConditionalOnProperty(prefix = "app.mail.transactional", name = "provider", havingValue = "brevo")
public class BrevoEmailDeliveryEventFeed implements EmailDeliveryEventFeed {

    private static final Logger log = LoggerFactory.getLogger(BrevoEmailDeliveryEventFeed.class);
    private static final String EVENTS_PATH = "/v3/smtp/statistics/events";
    private static final String API_KEY_HEADER = "api-key";
    private static final int UNAUTHORIZED = 401;
    private static final int FORBIDDEN = 403;

    private final RestClient restClient;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Autowired
    public BrevoEmailDeliveryEventFeed(@Value("${app.mail.brevo.api-url}") String apiUrl,
                                       @Value("${app.mail.brevo.api-key:}") String apiKey,
                                       @Value("${app.mail.brevo.connect-timeout-ms}") long connectTimeoutMillis,
                                       @Value("${app.mail.brevo.read-timeout-ms}") long readTimeoutMillis) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofMillis(connectTimeoutMillis)).build());
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMillis));
        this.restClient = RestClient.builder()
                .baseUrl(apiUrl)
                .requestFactory(requestFactory)
                .defaultHeader(API_KEY_HEADER, apiKey)
                .build();
    }

    @Override
    public List<EmailDeliveryEvent> fetchNewestFirst(LocalDate fromDate, LocalDate toDate, int limit, int offset) {
        int status;
        String body;
        try {
            var response = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path(EVENTS_PATH)
                            .queryParam("startDate", fromDate)
                            .queryParam("endDate", toDate)
                            .queryParam("limit", limit)
                            .queryParam("offset", offset)
                            .queryParam("sort", "desc")
                            .build())
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange((request, reply) -> new RawResponse(reply.getStatusCode().value(), reply.bodyTo(String.class)));
            status = response.status();
            body = response.body();
        } catch (ResourceAccessException failure) {
            log.warn("Brevo did not answer the email events query cause={}", failure.getCause() == null ? "unknown" : failure.getCause().getClass().getSimpleName());
            throw new TransactionalEmailDeliveryException("Brevo did not answer the email events query", failure);
        }
        if (status == UNAUTHORIZED || status == FORBIDDEN) {
            log.error("Brevo refused the credentials of the email events query status={}", status);
            throw new TransactionalEmailRejectedException("Brevo refused the credentials with status " + status, status, null);
        }
        if (status < 200 || status >= 300) {
            throw new TransactionalEmailDeliveryException("Brevo failed listing the email events with status " + status, null);
        }
        return toEvents(body);
    }

    List<EmailDeliveryEvent> toEvents(String body) {
        List<EmailDeliveryEvent> events = new ArrayList<>();
        for (JsonNode eventNode : readTree(body).path("events")) {
            toEvent(eventNode).ifPresent(events::add);
        }
        return events;
    }

    private Optional<EmailDeliveryEvent> toEvent(JsonNode eventNode) {
        JsonNode messageId = eventNode.path("messageId");
        JsonNode date = eventNode.path("date");
        if (!messageId.isString() || messageId.asString().isBlank() || !date.isString()) {
            return Optional.empty();
        }
        EmailDeliveryEventType type = typeOf(eventNode.path("event").asString(""));
        if (type == EmailDeliveryEventType.IGNORED) {
            return Optional.empty();
        }
        try {
            Instant occurredAt = OffsetDateTime.parse(date.asString()).toInstant();
            return Optional.of(new EmailDeliveryEvent(messageId.asString(), type, occurredAt));
        } catch (DateTimeParseException unreadableDate) {
            return Optional.empty();
        }
    }

    private EmailDeliveryEventType typeOf(String brevoEvent) {
        return switch (brevoEvent) {
            case "delivered" -> EmailDeliveryEventType.DELIVERED;
            case "hardBounces" -> EmailDeliveryEventType.HARD_BOUNCE;
            case "blocked" -> EmailDeliveryEventType.BLOCKED;
            case "invalid" -> EmailDeliveryEventType.INVALID_ADDRESS;
            case "error" -> EmailDeliveryEventType.PROVIDER_ERROR;
            case "spam" -> EmailDeliveryEventType.SPAM_COMPLAINT;
            default -> EmailDeliveryEventType.IGNORED;
        };
    }

    private JsonNode readTree(String body) {
        try {
            return jsonMapper.readTree(body == null ? "" : body);
        } catch (RuntimeException unreadable) {
            return jsonMapper.createObjectNode();
        }
    }

    private record RawResponse(int status, String body) {
    }
}

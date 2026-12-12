package com.red_escuela.backend.notification.delivery.infrastructure;

import com.red_escuela.backend.notification.delivery.domain.EmailDeliveryEvent;
import com.red_escuela.backend.notification.delivery.domain.EmailDeliveryEventType;
import com.red_escuela.backend.shared.mail.TransactionalEmailDeliveryException;
import com.red_escuela.backend.shared.mail.TransactionalEmailRejectedException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BrevoEmailDeliveryEventFeedTest {

    private static final String FAKE_API_KEY = "xkeysib-fake-email-key";

    private HttpServer server;
    private final AtomicReference<String> requestMethod = new AtomicReference<>();
    private final AtomicReference<String> requestPath = new AtomicReference<>();
    private final AtomicReference<String> requestQuery = new AtomicReference<>();
    private final AtomicReference<String> apiKeyHeader = new AtomicReference<>();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private BrevoEmailDeliveryEventFeed feed() {
        return new BrevoEmailDeliveryEventFeed("http://127.0.0.1:" + server.getAddress().getPort(), FAKE_API_KEY, 500, 300);
    }

    private void respond(int status, String body) {
        server.createContext("/", exchange -> {
            requestMethod.set(exchange.getRequestMethod());
            requestPath.set(exchange.getRequestURI().getPath());
            requestQuery.set(exchange.getRequestURI().getQuery());
            apiKeyHeader.set(exchange.getRequestHeaders().getFirst("api-key"));
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
    }

    private List<EmailDeliveryEvent> fetch() {
        return feed().fetchNewestFirst(LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 10), 500, 1000);
    }

    @Test
    void queryAsksTheEventsNewestFirstWithDatesPaginationAndTheApiKey() {
        respond(200, "{\"events\":[]}");

        fetch();

        assertThat(requestMethod.get()).isEqualTo("GET");
        assertThat(requestPath.get()).isEqualTo("/v3/smtp/statistics/events");
        assertThat(requestQuery.get()).contains("startDate=2026-03-09", "endDate=2026-03-10", "limit=500", "offset=1000", "sort=desc");
        assertThat(apiKeyHeader.get()).isEqualTo(FAKE_API_KEY);
    }

    @Test
    void relevantBrevoEventsAreTranslatedAndTheRestIsDropped() {
        respond(200, """
                {"events":[
                 {"email":"a@example.com","date":"2026-03-10T09:00:05Z","event":"delivered","messageId":"<m1@relay>"},
                 {"email":"b@example.com","date":"2026-03-10T09:01:00.250Z","event":"hardBounces","messageId":"<m2@relay>","reason":"550 user unknown"},
                 {"email":"c@example.com","date":"2026-03-10T09:02:00Z","event":"blocked","messageId":"<m3@relay>"},
                 {"email":"d@example.com","date":"2026-03-10T09:03:00Z","event":"invalid","messageId":"<m4@relay>"},
                 {"email":"e@example.com","date":"2026-03-10T09:04:00Z","event":"error","messageId":"<m5@relay>"},
                 {"email":"f@example.com","date":"2026-03-10T09:05:00Z","event":"spam","messageId":"<m6@relay>"},
                 {"email":"g@example.com","date":"2026-03-10T09:06:00Z","event":"softBounces","messageId":"<m7@relay>"},
                 {"email":"h@example.com","date":"2026-03-10T09:07:00Z","event":"opened","messageId":"<m8@relay>"},
                 {"email":"i@example.com","date":"2026-03-10T09:08:00Z","event":"requests","messageId":"<m9@relay>"}
                ]}""");

        assertThat(fetch()).containsExactly(
                new EmailDeliveryEvent("<m1@relay>", EmailDeliveryEventType.DELIVERED, Instant.parse("2026-03-10T09:00:05Z")),
                new EmailDeliveryEvent("<m2@relay>", EmailDeliveryEventType.HARD_BOUNCE, Instant.parse("2026-03-10T09:01:00.250Z")),
                new EmailDeliveryEvent("<m3@relay>", EmailDeliveryEventType.BLOCKED, Instant.parse("2026-03-10T09:02:00Z")),
                new EmailDeliveryEvent("<m4@relay>", EmailDeliveryEventType.INVALID_ADDRESS, Instant.parse("2026-03-10T09:03:00Z")),
                new EmailDeliveryEvent("<m5@relay>", EmailDeliveryEventType.PROVIDER_ERROR, Instant.parse("2026-03-10T09:04:00Z")),
                new EmailDeliveryEvent("<m6@relay>", EmailDeliveryEventType.SPAM_COMPLAINT, Instant.parse("2026-03-10T09:05:00Z")));
    }

    @Test
    void eventsWithoutMessageIdOrWithUnreadableDateAreSkipped() {
        respond(200, """
                {"events":[
                 {"date":"2026-03-10T09:00:00Z","event":"delivered"},
                 {"messageId":"<m1@relay>","date":"not-a-date","event":"delivered"},
                 {"messageId":"<m2@relay>","date":"2026-03-10T09:00:00Z","event":"delivered"}
                ]}""");

        assertThat(fetch()).extracting(EmailDeliveryEvent::providerMessageId).containsExactly("<m2@relay>");
    }

    @Test
    void responseWithoutEventsOrWithAnUnreadableBodyIsAnEmptyList() {
        respond(200, "not json");

        assertThat(fetch()).isEmpty();
    }

    @Test
    void serverErrorIsReportedAsAnOutage() {
        respond(503, "{\"message\":\"down\"}");

        assertThatThrownBy(this::fetch).isExactlyInstanceOf(TransactionalEmailDeliveryException.class);
    }

    @Test
    void rejectedCredentialsAreReportedApartFromAnOutage() {
        respond(401, "{\"code\":\"unauthorized\"}");

        assertThatThrownBy(this::fetch).isInstanceOf(TransactionalEmailRejectedException.class);
    }

    @Test
    void unreachableProviderIsReportedAsAnOutage() {
        int closedPort = server.getAddress().getPort();
        server.stop(0);
        BrevoEmailDeliveryEventFeed feed = new BrevoEmailDeliveryEventFeed("http://127.0.0.1:" + closedPort, FAKE_API_KEY, 200, 200);

        assertThatThrownBy(() -> feed.fetchNewestFirst(LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 10), 500, 0))
                .isInstanceOf(TransactionalEmailDeliveryException.class);
    }
}

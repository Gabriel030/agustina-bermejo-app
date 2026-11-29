package com.red_escuela.backend.notification.delivery.infrastructure;

import com.red_escuela.backend.notification.delivery.domain.WhatsAppDeliveryEvent;
import com.red_escuela.backend.notification.delivery.domain.WhatsAppDeliveryEventType;
import com.red_escuela.backend.notification.delivery.specialist.WhatsAppProviderCredentialsRejectedException;
import com.red_escuela.backend.notification.delivery.specialist.WhatsAppProviderUnavailableException;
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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BrevoWhatsAppDeliveryEventFeedTest {

    private static final String FAKE_API_KEY = "xkeysib-fake-whatsapp-key";

    private HttpServer server;
    private final AtomicReference<String> requestMethod = new AtomicReference<>();
    private final AtomicReference<String> requestPath = new AtomicReference<>();
    private final AtomicReference<String> requestQuery = new AtomicReference<>();
    private final AtomicReference<String> apiKeyHeader = new AtomicReference<>();
    private final CountDownLatch releaseHangingRequest = new CountDownLatch(1);

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
    }

    @AfterEach
    void stopServer() {
        releaseHangingRequest.countDown();
        server.stop(0);
    }

    private BrevoWhatsAppDeliveryEventFeed feed() {
        var properties = new BrevoWhatsAppProperties("http://127.0.0.1:" + server.getAddress().getPort(), FAKE_API_KEY, "5491155550000", 500, 300);
        return new BrevoWhatsAppDeliveryEventFeed(new BrevoWhatsAppClient(properties), new BrevoWhatsAppTranslator(properties));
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

    private List<WhatsAppDeliveryEvent> fetch() {
        return feed().fetchEventsOldestFirst(LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 10), 2500, 5000);
    }

    @Test
    void queryAsksTheEventsOldestFirstWithDatesPaginationAndTheApiKey() {
        respond(200, "{\"events\":[]}");

        fetch();

        assertThat(requestMethod.get()).isEqualTo("GET");
        assertThat(requestPath.get()).isEqualTo("/v3/whatsapp/statistics/events");
        assertThat(requestQuery.get()).contains("startDate=2026-03-09", "endDate=2026-03-10", "limit=2500", "offset=5000", "sort=asc");
        assertThat(apiKeyHeader.get()).isEqualTo(FAKE_API_KEY);
    }

    @Test
    void everyBrevoEventTypeIsTranslatedWithMessageIdInstantAndReason() {
        respond(200, """
                {"events":[
                 {"contactNumber":"5491112345678","date":"2026-03-10T09:00:00Z","event":"sent","messageId":"m1","senderNumber":"1"},
                 {"contactNumber":"5491112345678","date":"2026-03-10T09:00:05Z","event":"delivered","messageId":"m1","senderNumber":"1"},
                 {"contactNumber":"5491112345678","date":"2026-03-10T09:10:00.250Z","event":"read","messageId":"m1","senderNumber":"1"},
                 {"contactNumber":"5491112345678","date":"2026-03-10T09:11:00Z","event":"error","messageId":"m2","senderNumber":"1","reason":"error reason"},
                 {"contactNumber":"5491112345678","date":"2026-03-10T09:12:00Z","event":"soft-bounce","messageId":"m3","senderNumber":"1","reason":"invalid whatsapp contact"},
                 {"contactNumber":"5491112345678","date":"2026-03-10T09:13:00Z","event":"unsubscribe","messageId":"m4","senderNumber":"1"},
                 {"contactNumber":"5491112345678","date":"2026-03-10T09:14:00Z","event":"reply","messageId":"m5","senderNumber":"1","body":"hola"},
                 {"contactNumber":"5491112345678","date":"2026-03-10T09:15:00Z","event":"something-new","messageId":"m6","senderNumber":"1"}
                ]}""");

        List<WhatsAppDeliveryEvent> events = fetch();

        assertThat(events).containsExactly(
                new WhatsAppDeliveryEvent("m1", WhatsAppDeliveryEventType.SENT, Instant.parse("2026-03-10T09:00:00Z"), null),
                new WhatsAppDeliveryEvent("m1", WhatsAppDeliveryEventType.DELIVERED, Instant.parse("2026-03-10T09:00:05Z"), null),
                new WhatsAppDeliveryEvent("m1", WhatsAppDeliveryEventType.READ, Instant.parse("2026-03-10T09:10:00.250Z"), null),
                new WhatsAppDeliveryEvent("m2", WhatsAppDeliveryEventType.ERROR, Instant.parse("2026-03-10T09:11:00Z"), "error reason"),
                new WhatsAppDeliveryEvent("m3", WhatsAppDeliveryEventType.SOFT_BOUNCE, Instant.parse("2026-03-10T09:12:00Z"), "invalid whatsapp contact"),
                new WhatsAppDeliveryEvent("m4", WhatsAppDeliveryEventType.UNSUBSCRIBE, Instant.parse("2026-03-10T09:13:00Z"), null),
                new WhatsAppDeliveryEvent("m5", WhatsAppDeliveryEventType.REPLY, Instant.parse("2026-03-10T09:14:00Z"), null),
                new WhatsAppDeliveryEvent("m6", WhatsAppDeliveryEventType.UNKNOWN, Instant.parse("2026-03-10T09:15:00Z"), null));
    }

    @Test
    void eventsWithoutMessageIdOrWithUnreadableDateAreSkipped() {
        respond(200, """
                {"events":[
                 {"date":"2026-03-10T09:00:00Z","event":"delivered"},
                 {"messageId":"m1","date":"not-a-date","event":"delivered"},
                 {"messageId":"m2","date":"2026-03-10T09:00:00Z","event":"delivered"}
                ]}""");

        assertThat(fetch()).extracting(WhatsAppDeliveryEvent::providerMessageId).containsExactly("m2");
    }

    @Test
    void responseWithoutEventsIsAnEmptyList() {
        respond(200, "{}");

        assertThat(fetch()).isEmpty();
    }

    @Test
    void serverErrorIsReportedAsUnavailableSoTheCursorDoesNotAdvance() {
        respond(503, "{\"message\":\"down\"}");

        assertThatThrownBy(this::fetch).isInstanceOf(WhatsAppProviderUnavailableException.class);
    }

    @Test
    void rejectedCredentialsAreReportedWithTheirOwnExceptionDistinctFromAnOutage() {
        respond(401, "{\"code\":\"unauthorized\"}");

        assertThatThrownBy(this::fetch).isInstanceOf(WhatsAppProviderCredentialsRejectedException.class);
    }

    @Test
    void forbiddenCredentialsAreReportedWithTheirOwnException() {
        respond(403, "{}");

        assertThatThrownBy(this::fetch).isInstanceOf(WhatsAppProviderCredentialsRejectedException.class);
    }

    @Test
    void aServiceOutageIsNotReportedAsRejectedCredentials() {
        respond(503, "{}");

        assertThatThrownBy(this::fetch).isNotInstanceOf(WhatsAppProviderCredentialsRejectedException.class);
    }

    @Test
    void connectionToAClosedPortIsReportedAsUnavailable() {
        server.stop(0);

        assertThatThrownBy(this::fetch).isInstanceOf(WhatsAppProviderUnavailableException.class);
    }

    @Test
    void theApiKeyNeverAppearsInTheErrorMessage() {
        respond(500, "{}");

        assertThatThrownBy(this::fetch).hasMessageNotContaining(FAKE_API_KEY);
    }
}

package com.red_escuela.backend.notification.delivery.infrastructure;

import com.red_escuela.backend.notification.delivery.specialist.WhatsAppProviderRejectedException;
import com.red_escuela.backend.notification.delivery.specialist.WhatsAppProviderUnavailableException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(OutputCaptureExtension.class)
class BrevoWhatsAppProviderTest {

    private static final String FAKE_API_KEY = "xkeysib-fake-whatsapp-key";
    private static final String RECIPIENT = "+5491112345678";

    private HttpServer server;
    private final AtomicReference<String> requestMethod = new AtomicReference<>();
    private final AtomicReference<String> requestPath = new AtomicReference<>();
    private final AtomicReference<String> apiKeyHeader = new AtomicReference<>();
    private final AtomicReference<String> requestBody = new AtomicReference<>();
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

    private BrevoWhatsAppProvider provider() {
        var properties = new BrevoWhatsAppProperties("http://127.0.0.1:" + server.getAddress().getPort(), FAKE_API_KEY, "5491155550000", 500, 300);
        return new BrevoWhatsAppProvider(new BrevoWhatsAppClient(properties), new BrevoWhatsAppTranslator(properties));
    }

    private void respond(int status, String body) {
        server.createContext("/", exchange -> {
            requestMethod.set(exchange.getRequestMethod());
            requestPath.set(exchange.getRequestURI().getPath());
            apiKeyHeader.set(exchange.getRequestHeaders().getFirst("api-key"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
    }

    @Test
    void successfulSendPostsTheTemplateWithTheApiKeyAndReturnsTheMessageId() {
        respond(201, "{\"messageId\":\"23befbae-1505-47a8-bd27-e30ef739f32c\"}");

        var receipt = provider().sendTemplate(RECIPIENT, "465118589032810", "es_AR", List.of());

        assertThat(receipt.providerMessageId()).isEqualTo("23befbae-1505-47a8-bd27-e30ef739f32c");
        assertThat(requestMethod.get()).isEqualTo("POST");
        assertThat(requestPath.get()).isEqualTo("/v3/whatsapp/sendMessage");
        assertThat(apiKeyHeader.get()).isEqualTo(FAKE_API_KEY);
        assertThat(requestBody.get()).contains("\"templateId\":465118589032810", "\"senderNumber\":\"5491155550000\"",
                "\"contactNumbers\":[\"5491112345678\"]");
    }

    @Test
    void policyErrorIsRejectedWithTheProviderCodeAndNotRetried() {
        respond(400, "{\"code\":\"permission_denied\",\"message\":\"Template not approved\"}");

        assertThatThrownBy(() -> provider().sendTemplate(RECIPIENT, "123", "es_AR", List.of()))
                .isInstanceOfSatisfying(WhatsAppProviderRejectedException.class, rejection -> {
                    assertThat(rejection.statusCode()).isEqualTo(400);
                    assertThat(rejection.errorCode()).isEqualTo("permission_denied");
                });
    }

    @Test
    void serverErrorIsUnavailableSoTheDeliveryIsRetried() {
        respond(503, "{\"message\":\"down\"}");

        assertThatThrownBy(() -> provider().sendTemplate(RECIPIENT, "123", "es_AR", List.of()))
                .isInstanceOf(WhatsAppProviderUnavailableException.class);
    }

    @Test
    void tooManyRequestsIsUnavailableSoTheDeliveryIsRetried() {
        respond(429, "{\"code\":\"too_many_requests\"}");

        assertThatThrownBy(() -> provider().sendTemplate(RECIPIENT, "123", "es_AR", List.of()))
                .isInstanceOf(WhatsAppProviderUnavailableException.class);
    }

    @Test
    void readTimeoutIsUnavailableSoTheDeliveryIsRetried() {
        server.createContext("/", exchange -> {
            try {
                releaseHangingRequest.await();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
            exchange.close();
        });

        assertThatThrownBy(() -> provider().sendTemplate(RECIPIENT, "123", "es_AR", List.of()))
                .isInstanceOf(WhatsAppProviderUnavailableException.class);
    }

    @Test
    void logsNeverContainTheApiKeyNorTheRecipientNumber(CapturedOutput output) {
        respond(400, "{\"code\":\"invalid_parameter\",\"message\":\"bad number 5491112345678\"}");

        assertThatThrownBy(() -> provider().sendTemplate(RECIPIENT, "123", "es_AR", List.of()))
                .isInstanceOf(WhatsAppProviderRejectedException.class);
        server.removeContext("/");
        server.createContext("/", exchange -> {
            try {
                releaseHangingRequest.await();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
            exchange.close();
        });
        assertThatThrownBy(() -> provider().sendTemplate(RECIPIENT, "123", "es_AR", List.of()))
                .isInstanceOf(WhatsAppProviderUnavailableException.class);

        assertThat(output.getAll()).doesNotContain(FAKE_API_KEY, "5491112345678");
    }

    @Test
    void propertiesToStringDoesNotExposeTheApiKey() {
        var properties = new BrevoWhatsAppProperties("http://x", FAKE_API_KEY, "5491155550000", 1, 1);

        assertThat(properties.toString()).doesNotContain(FAKE_API_KEY);
    }
}

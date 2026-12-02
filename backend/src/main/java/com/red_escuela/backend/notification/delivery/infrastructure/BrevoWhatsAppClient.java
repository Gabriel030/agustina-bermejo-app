package com.red_escuela.backend.notification.delivery.infrastructure;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;

@Component
@ConditionalOnProperty(prefix = "app.broadcast.providers.whatsapp", name = "provider", havingValue = "brevo")
public class BrevoWhatsAppClient {

    private static final String SEND_MESSAGE_PATH = "/v3/whatsapp/sendMessage";
    private static final String STATISTICS_EVENTS_PATH = "/v3/whatsapp/statistics/events";
    private static final String API_KEY_HEADER = "api-key";

    private final RestClient restClient;

    public BrevoWhatsAppClient(BrevoWhatsAppProperties properties) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofMillis(properties.connectTimeoutMs())).build());
        requestFactory.setReadTimeout(Duration.ofMillis(properties.readTimeoutMs()));
        this.restClient = RestClient.builder()
                .baseUrl(properties.apiUrl())
                .requestFactory(requestFactory)
                .defaultHeader(API_KEY_HEADER, properties.apiKey())
                .build();
    }

    BrevoRawResponse getStatisticsEvents(LocalDate startDate, LocalDate endDate, int limit, int offset) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder.path(STATISTICS_EVENTS_PATH)
                        .queryParam("startDate", startDate)
                        .queryParam("endDate", endDate)
                        .queryParam("limit", limit)
                        .queryParam("offset", offset)
                        .queryParam("sort", "asc")
                        .build())
                .accept(MediaType.APPLICATION_JSON)
                .exchange((request, response) -> new BrevoRawResponse(response.getStatusCode().value(), response.bodyTo(String.class)));
    }

    BrevoRawResponse postSendMessage(Map<String, Object> requestBody) {
        return restClient.post()
                .uri(SEND_MESSAGE_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .exchange((request, response) -> new BrevoRawResponse(response.getStatusCode().value(), response.bodyTo(String.class)));
    }
}

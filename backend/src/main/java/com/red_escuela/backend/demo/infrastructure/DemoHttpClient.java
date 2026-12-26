package com.red_escuela.backend.demo.infrastructure;

import com.red_escuela.backend.demo.DemoPersona;
import org.springframework.http.MediaType;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

public class DemoHttpClient {

    private static final String TOKEN_EXPIRED_CODE = "TOKEN_EXPIRED";

    private final RestClient restClient;
    private final Map<String, String> tokensByUsername = new HashMap<>();

    public DemoHttpClient(int port) {
        this.restClient = RestClient.builder().baseUrl("http://localhost:" + port).build();
    }

    public JsonNode post(String username, String path, Object body) {
        return describingFailure("POST", path, () -> withRenewedTokenOnExpiry(username, token -> restClient.post().uri(path)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body == null ? Map.of() : body)
                .retrieve()
                .body(JsonNode.class)));
    }

    public JsonNode post(String username, String path, Object body, Map<String, String> headers) {
        return describingFailure("POST", path, () -> withRenewedTokenOnExpiry(username, token -> restClient.post().uri(path)
                .header("Authorization", "Bearer " + token)
                .headers(target -> headers.forEach(target::set))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body == null ? Map.of() : body)
                .retrieve()
                .body(JsonNode.class)));
    }

    public JsonNode postMultipart(String username, String path, MultiValueMap<String, Object> parts, Map<String, String> headers) {
        return describingFailure("POST", path, () -> withRenewedTokenOnExpiry(username, token -> restClient.post().uri(path)
                .header("Authorization", "Bearer " + token)
                .headers(target -> headers.forEach(target::set))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(parts)
                .retrieve()
                .body(JsonNode.class)));
    }

    public Outcome tryPost(String username, String path, Object body) {
        try {
            return new Outcome(201, withRenewedTokenOnExpiry(username, token -> restClient.post().uri(path)
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body == null ? Map.of() : body)
                    .retrieve()
                    .body(JsonNode.class)));
        } catch (RestClientResponseException failure) {
            return new Outcome(failure.getStatusCode().value(), failure.getResponseBodyAs(JsonNode.class));
        }
    }

    public void forgetTokens() {
        tokensByUsername.clear();
    }

    public record Outcome(int status, JsonNode body) {
        public boolean succeeded() {
            return status < 400;
        }

        public String code() {
            return body == null ? "" : body.path("code").asString("");
        }
    }

    public JsonNode put(String username, String path, Object body) {
        return describingFailure("PUT", path, () -> withRenewedTokenOnExpiry(username, token -> restClient.put().uri(path)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class)));
    }

    public JsonNode get(String username, String path) {
        return describingFailure("GET", path, () -> withRenewedTokenOnExpiry(username, token -> restClient.get().uri(path)
                .header("Authorization", "Bearer " + token)
                .retrieve()
                .body(JsonNode.class)));
    }

    public void download(String username, String path) {
        describingFailure("GET", path, () -> withRenewedTokenOnExpiry(username, token -> {
            restClient.get().uri(path)
                    .header("Authorization", "Bearer " + token)
                    .accept(MediaType.APPLICATION_PDF)
                    .retrieve()
                    .toBodilessEntity();
            return null;
        }));
    }

    public JsonNode getOrNull(String username, String path) {
        try {
            return withRenewedTokenOnExpiry(username, token -> restClient.get().uri(path)
                    .header("Authorization", "Bearer " + token)
                    .retrieve()
                    .body(JsonNode.class));
        } catch (HttpClientErrorException.NotFound notFound) {
            return null;
        }
    }

    private JsonNode describingFailure(String method, String path, Supplier<JsonNode> call) {
        try {
            return call.get();
        } catch (RestClientResponseException failure) {
            throw new IllegalStateException(method + " " + path + " respondió " + failure.getStatusCode().value()
                    + ": " + failure.getResponseBodyAsString(), failure);
        }
    }

    public JsonNode getPublic(String path) {
        return restClient.get().uri(path).retrieve().body(JsonNode.class);
    }

    public JsonNode register(Object body) {
        return restClient.post().uri("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);
    }

    private JsonNode withRenewedTokenOnExpiry(String username, Function<String, JsonNode> call) {
        try {
            return call.apply(tokenFor(username));
        } catch (RestClientResponseException failure) {
            if (!isTokenExpired(failure)) {
                throw failure;
            }
            tokensByUsername.remove(username);
            return call.apply(tokenFor(username));
        }
    }

    private boolean isTokenExpired(RestClientResponseException failure) {
        boolean unauthorized = failure.getStatusCode().value() == 401;
        JsonNode body = failure.getResponseBodyAs(JsonNode.class);
        boolean expiredCode = body != null && TOKEN_EXPIRED_CODE.equals(body.path("code").asString(""));
        return unauthorized && expiredCode;
    }

    private String tokenFor(String username) {
        return tokensByUsername.computeIfAbsent(username, this::login);
    }

    private String login(String username) {
        JsonNode response = restClient.post().uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("username", username, "password", DemoPersona.PASSWORD))
                .retrieve()
                .body(JsonNode.class);
        return response.get("accessToken").asString("");
    }
}

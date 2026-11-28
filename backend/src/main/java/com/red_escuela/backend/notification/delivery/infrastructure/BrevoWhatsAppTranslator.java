package com.red_escuela.backend.notification.delivery.infrastructure;

import com.red_escuela.backend.notification.delivery.domain.ProviderReceipt;
import com.red_escuela.backend.notification.delivery.specialist.WhatsAppProviderRejectedException;
import com.red_escuela.backend.notification.delivery.specialist.WhatsAppProviderUnavailableException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(prefix = "app.broadcast.providers.whatsapp", name = "provider", havingValue = "brevo")
public class BrevoWhatsAppTranslator {

    static final String INVALID_TEMPLATE_ID = "INVALID_TEMPLATE_ID";
    static final String TEMPLATE_VARIABLES_NOT_SUPPORTED = "TEMPLATE_VARIABLES_NOT_SUPPORTED";
    private static final int BAD_REQUEST = 400;
    private static final int TOO_MANY_REQUESTS = 429;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final String senderNumber;

    public BrevoWhatsAppTranslator(BrevoWhatsAppProperties properties) {
        this.senderNumber = digitsOnly(properties.senderNumber());
    }

    Map<String, Object> toSendMessageRequest(String to, String templateId, List<String> variables) {
        if (!variables.isEmpty()) {
            throw new WhatsAppProviderRejectedException(BAD_REQUEST, TEMPLATE_VARIABLES_NOT_SUPPORTED);
        }
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("templateId", numericTemplateId(templateId));
        request.put("senderNumber", senderNumber);
        request.put("contactNumbers", List.of(digitsOnly(to)));
        return request;
    }

    ProviderReceipt toReceipt(BrevoRawResponse response) {
        int status = response.status();
        if (status >= 200 && status < 300) {
            return new ProviderReceipt(messageIdOf(response));
        }
        if (status >= 400 && status < 500 && status != TOO_MANY_REQUESTS) {
            throw new WhatsAppProviderRejectedException(status, errorCodeOf(response));
        }
        throw new WhatsAppProviderUnavailableException("Brevo failed with status " + status, null);
    }

    WhatsAppProviderUnavailableException toUnavailable(RuntimeException cause) {
        return new WhatsAppProviderUnavailableException("Brevo did not answer", cause);
    }

    private long numericTemplateId(String templateId) {
        try {
            return Long.parseLong(templateId.strip());
        } catch (NumberFormatException notNumeric) {
            throw new WhatsAppProviderRejectedException(BAD_REQUEST, INVALID_TEMPLATE_ID);
        }
    }

    private String messageIdOf(BrevoRawResponse response) {
        JsonNode messageId = readTree(response.body()).path("messageId");
        if (!messageId.isString() || messageId.asString().isBlank()) {
            throw new WhatsAppProviderUnavailableException("Brevo answered without a messageId", null);
        }
        return messageId.asString();
    }

    private String errorCodeOf(BrevoRawResponse response) {
        JsonNode code = readTree(response.body()).path("code");
        if (code.isString() && !code.asString().isBlank()) {
            return code.asString();
        }
        return "HTTP_" + response.status();
    }

    private JsonNode readTree(String body) {
        try {
            return jsonMapper.readTree(body == null ? "" : body);
        } catch (RuntimeException unreadable) {
            return jsonMapper.createObjectNode();
        }
    }

    private static String digitsOnly(String phoneNumber) {
        return phoneNumber == null ? "" : phoneNumber.replaceAll("\\D", "");
    }
}

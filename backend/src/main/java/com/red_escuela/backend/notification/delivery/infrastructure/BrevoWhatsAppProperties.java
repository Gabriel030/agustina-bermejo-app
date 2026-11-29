package com.red_escuela.backend.notification.delivery.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.broadcast.providers.whatsapp.brevo")
public record BrevoWhatsAppProperties(String apiUrl, String apiKey, String senderNumber, long connectTimeoutMs, long readTimeoutMs) {

    @Override
    public String toString() {
        return "BrevoWhatsAppProperties[apiUrl=" + apiUrl + "]";
    }
}

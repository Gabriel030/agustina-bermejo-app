package com.red_escuela.backend.platform.specialist;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class EnvironmentWhatsAppProviderConfiguration implements WhatsAppProviderConfiguration {

    private static final String NONE = "none";

    private static final String BREVO = "brevo";

    private final String provider;
    private final boolean brevoCredentialsComplete;

    public EnvironmentWhatsAppProviderConfiguration(
            @Value("${app.broadcast.providers.whatsapp.provider:none}") String provider,
            @Value("${app.broadcast.providers.whatsapp.brevo.api-key:}") String apiKey,
            @Value("${app.broadcast.providers.whatsapp.brevo.sender-number:}") String senderNumber) {
        this.provider = provider == null || provider.isBlank() ? NONE : provider.strip().toLowerCase(Locale.ROOT);
        this.brevoCredentialsComplete = !isBlank(apiKey) && !isBlank(senderNumber);
    }

    @Override
    public boolean isConfigured() {
        return BREVO.equals(provider) && brevoCredentialsComplete;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @Override
    public String name() {
        return provider;
    }
}

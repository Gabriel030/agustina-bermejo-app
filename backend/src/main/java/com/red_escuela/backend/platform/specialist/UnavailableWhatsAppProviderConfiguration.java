package com.red_escuela.backend.platform.specialist;

import org.springframework.stereotype.Component;

@Component
public class UnavailableWhatsAppProviderConfiguration implements WhatsAppProviderConfiguration {

    private static final String NONE = "none";

    @Override
    public boolean isConfigured() {
        return false;
    }

    @Override
    public String name() {
        return NONE;
    }
}

package com.red_escuela.backend.platform.specialist;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EnvironmentWhatsAppProviderConfigurationTest {

    @Test
    void brevoWithKeyAndSenderNumberIsConfigured() {
        var configuration = new EnvironmentWhatsAppProviderConfiguration("brevo", "key", "5491155550000");

        assertThat(configuration.isConfigured()).isTrue();
        assertThat(configuration.name()).isEqualTo("brevo");
    }

    @Test
    void brevoWithoutApiKeyIsNotConfigured() {
        assertThat(new EnvironmentWhatsAppProviderConfiguration("brevo", "", "5491155550000").isConfigured()).isFalse();
    }

    @Test
    void brevoWithoutSenderNumberIsNotConfigured() {
        assertThat(new EnvironmentWhatsAppProviderConfiguration("brevo", "key", " ").isConfigured()).isFalse();
    }

    @Test
    void noneIsNotConfiguredEvenWithCredentials() {
        var configuration = new EnvironmentWhatsAppProviderConfiguration("none", "key", "5491155550000");

        assertThat(configuration.isConfigured()).isFalse();
    }

    @Test
    void blankProviderDefaultsToNone() {
        assertThat(new EnvironmentWhatsAppProviderConfiguration(" ", "key", "5491155550000").name()).isEqualTo("none");
    }

    @Test
    void metaIsNoLongerASupportedProvider() {
        assertThat(new EnvironmentWhatsAppProviderConfiguration("meta", "key", "5491155550000").isConfigured()).isFalse();
    }
}

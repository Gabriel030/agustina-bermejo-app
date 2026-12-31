package com.red_escuela.backend.platform.specialist;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UnavailableWhatsAppProviderConfigurationTest {

    @Test
    void noProviderIsReportedAsNotConfigured() {
        var configuration = new UnavailableWhatsAppProviderConfiguration();

        assertThat(configuration.isConfigured()).isFalse();
        assertThat(configuration.name()).isEqualTo("none");
    }
}

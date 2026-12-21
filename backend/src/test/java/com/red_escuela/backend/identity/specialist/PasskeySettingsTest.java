package com.red_escuela.backend.identity.specialist;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasskeySettingsTest {

    private static final String RP_ID = "plataforma.example.edu.ar";
    private static final String ORIGIN = "https://plataforma.example.edu.ar";

    private static PasskeySettings settings(boolean enabled, String rpId, String origins, boolean localProfile) {
        MockEnvironment environment = new MockEnvironment();
        if (localProfile) {
            environment.setActiveProfiles("local");
        }
        return new PasskeySettings(enabled, rpId, "Red Escuela", origins, 10, 120, true, 30, environment);
    }

    @Test
    void disabledSettingsAreNeverValidated() {
        assertThatCode(() -> settings(false, "", "", false)).doesNotThrowAnyException();
        assertThat(settings(false, "", "", false).enabled()).isFalse();
    }

    @Test
    void validSettingsExposeTheirValues() {
        PasskeySettings settings = settings(true, RP_ID, ORIGIN + ", https://app." + RP_ID, false);

        assertThat(settings.enabled()).isTrue();
        assertThat(settings.rpId()).isEqualTo(RP_ID);
        assertThat(settings.allowedOrigins()).containsExactlyInAnyOrder(ORIGIN, "https://app." + RP_ID);
        assertThat(settings.maxPerPerson()).isEqualTo(10);
        assertThat(settings.challengeSeconds()).isEqualTo(120);
        assertThat(settings.satisfiesMfa()).isTrue();
    }

    @Test
    void startupFailsWhenRpIdIsEmpty() {
        assertThatThrownBy(() -> settings(true, "", ORIGIN, false)).isInstanceOf(IllegalStateException.class).hasMessageContaining("rp-id");
    }

    @Test
    void startupFailsWhenRpIdIsAnIpAddress() {
        assertThatThrownBy(() -> settings(true, "192.168.10.1", "https://192.168.10.1", false))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("dirección IP");
        assertThatThrownBy(() -> settings(true, "::1", "https://[::1]", false))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("dirección IP");
    }

    @Test
    void startupFailsWhenRpIdHasUppercaseSchemePortOrPath() {
        assertThatThrownBy(() -> settings(true, "Plataforma.example.edu.ar", ORIGIN, false)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> settings(true, "https://" + RP_ID, ORIGIN, false)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> settings(true, RP_ID + ":443", ORIGIN, false)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> settings(true, RP_ID + "/", ORIGIN, false)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void startupFailsWhenNoOriginIsConfigured() {
        assertThatThrownBy(() -> settings(true, RP_ID, " , ", false)).isInstanceOf(IllegalStateException.class).hasMessageContaining("allowed-origins");
    }

    @Test
    void startupFailsWhenOriginHostIsOutsideRpId() {
        assertThatThrownBy(() -> settings(true, RP_ID, "https://otro.example.edu.ar", false))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("no pertenece");
        assertThatThrownBy(() -> settings(true, RP_ID, "https://evil" + RP_ID, false))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("no pertenece");
    }

    @Test
    void startupFailsWhenOriginIsNotPlainHttpsOrigin() {
        assertThatThrownBy(() -> settings(true, RP_ID, ORIGIN + "/", false)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> settings(true, RP_ID, "http://" + RP_ID, false)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> settings(true, RP_ID, ORIGIN + "/login", false)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void startupAllowsLocalhostOnlyInLocalProfile() {
        assertThatThrownBy(() -> settings(true, "localhost", "http://localhost:5173", false))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("perfil local");
        assertThatCode(() -> settings(true, "localhost", "http://localhost:5173", true)).doesNotThrowAnyException();
    }

    @Test
    void localhostOriginRequiresLocalhostRpId() {
        assertThatThrownBy(() -> settings(true, RP_ID, "http://localhost:5173", true))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("rp-id=localhost");
    }

    @Test
    void startupFailsWhenLimitsAreNotPositive() {
        MockEnvironment environment = new MockEnvironment();
        assertThatThrownBy(() -> new PasskeySettings(true, RP_ID, "Red Escuela", ORIGIN, 0, 120, true, 30, environment))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("max-per-person");
        assertThatThrownBy(() -> new PasskeySettings(true, RP_ID, "Red Escuela", ORIGIN, 10, 0, true, 30, environment))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("challenge-seconds");
    }
}

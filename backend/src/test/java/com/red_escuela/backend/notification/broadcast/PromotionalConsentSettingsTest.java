package com.red_escuela.backend.notification.broadcast;

import com.red_escuela.backend.notification.broadcast.domain.BroadcastCategory;
import com.red_escuela.backend.notification.broadcast.exception.PromotionalConsentDisabledException;
import com.red_escuela.backend.notification.broadcast.specialist.PromotionalConsentSettings;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PromotionalConsentSettingsTest {

    @Test
    void disabledSwitchRejectsGrantingPromotionalConsent() {
        PromotionalConsentSettings settings = new PromotionalConsentSettings(false);

        assertThatThrownBy(() -> settings.requireAllowed(BroadcastCategory.PROMOTIONAL, true))
                .isInstanceOf(PromotionalConsentDisabledException.class);
    }

    @Test
    void disabledSwitchStillAllowsRevokingPromotionalConsent() {
        assertThatCode(() -> new PromotionalConsentSettings(false).requireAllowed(BroadcastCategory.PROMOTIONAL, false))
                .doesNotThrowAnyException();
    }

    @Test
    void enabledSwitchAllowsGrantingPromotionalConsent() {
        assertThatCode(() -> new PromotionalConsentSettings(true).requireAllowed(BroadcastCategory.PROMOTIONAL, true))
                .doesNotThrowAnyException();
    }
}

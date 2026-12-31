package com.red_escuela.backend.notification.delivery.specialist;

import com.red_escuela.backend.notification.delivery.domain.EmailDispatchWindow;
import java.util.List;
import com.red_escuela.backend.notification.delivery.domain.EmailDispatchSettings;

import java.time.LocalDate;

public interface EmailDispatchSettingsSource {

    EmailDispatchSettings settingsEffectiveOn(LocalDate date);

    default List<EmailDispatchWindow> policyWindowsEffectiveOn(LocalDate date) {
        return List.of();
    }
}

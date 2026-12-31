package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.billing.api.ReminderPolicyEmailSettingsQuery;
import java.util.List;
import com.red_escuela.backend.billing.api.CollectionReminderEmailSettings;
import com.red_escuela.backend.billing.api.CollectionReminderEmailSettingsQuery;
import com.red_escuela.backend.notification.delivery.domain.EmailDispatchSettings;
import com.red_escuela.backend.notification.delivery.domain.EmailDispatchWindow;
import com.red_escuela.backend.notification.delivery.specialist.EmailDispatchSettingsSource;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class BillingEmailDispatchSettingsSource implements EmailDispatchSettingsSource {

    private final CollectionReminderEmailSettingsQuery settingsQuery;
    private final ReminderPolicyEmailSettingsQuery policySettingsQuery;

    public BillingEmailDispatchSettingsSource(CollectionReminderEmailSettingsQuery settingsQuery, ReminderPolicyEmailSettingsQuery policySettingsQuery) {
        this.policySettingsQuery = policySettingsQuery;
        this.settingsQuery = settingsQuery;
    }

    @Override
    public EmailDispatchSettings settingsEffectiveOn(LocalDate date) {
        CollectionReminderEmailSettings settings = settingsQuery.settingsEffectiveOn(date);
        return new EmailDispatchSettings(new EmailDispatchWindow(settings.windowStart(), settings.windowEnd()), settings.dailyCap());
    }

    @Override
    public List<EmailDispatchWindow> policyWindowsEffectiveOn(LocalDate date) {
        return policySettingsQuery.policyWindowsEffectiveOn(date).stream().map(window -> new EmailDispatchWindow(window.start(), window.end())).toList();
    }
}

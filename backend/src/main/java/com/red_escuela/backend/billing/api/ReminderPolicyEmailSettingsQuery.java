package com.red_escuela.backend.billing.api;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReminderPolicyEmailSettingsQuery {

    Optional<ReminderPolicyEmailSettings> settingsForInvoices(List<Long> invoiceIdsByPrecedence, LocalDate date);

    List<ReminderPolicyWindow> policyWindowsEffectiveOn(LocalDate date);
}

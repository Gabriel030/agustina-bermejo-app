package com.red_escuela.backend.billing.configuration.dto;

import com.red_escuela.backend.billing.configuration.domain.AnnualUpfrontSettings;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record AnnualUpfrontSettingsValues(@NotNull LocalDate requestDeadline, @NotNull Integer paymentDeadlineHours) {

    public AnnualUpfrontSettings toSettings() {
        return new AnnualUpfrontSettings(requestDeadline, paymentDeadlineHours);
    }

    public static AnnualUpfrontSettingsValues from(AnnualUpfrontSettings settings) {
        return new AnnualUpfrontSettingsValues(settings.requestDeadline(), settings.paymentDeadlineHours());
    }
}

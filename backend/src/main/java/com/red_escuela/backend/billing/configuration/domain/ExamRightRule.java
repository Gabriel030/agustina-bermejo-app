package com.red_escuela.backend.billing.configuration.domain;

import java.time.LocalDate;

public record ExamRightRule(boolean issuanceEnabled, int freeMonths) implements ConfigurationValues {

    public static final int MAX_FREE_MONTHS = 120;

    public ExamRightRule {
        if (freeMonths < 0 || freeMonths > MAX_FREE_MONTHS) {
            throw new InvalidConfigurationValuesException("Los meses sin costo van de 0 a " + MAX_FREE_MONTHS);
        }
    }

    public LocalDate lastFreeDay(LocalDate courseworkApprovedOn) {
        return courseworkApprovedOn.plusMonths(freeMonths);
    }

    @Override
    public ConfigurationScope scope() {
        return ConfigurationScope.EXAM_RIGHT;
    }
}

package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Money;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

public record SavedForecastSnapshot(Long id, LocalDate cutoffDate, LocalDateTime savedAt, String savedBy, Long programId, Long courseId,
                                    ForecastAssumptions assumptions, Money total, Optional<ForecastDeviation> deviation) {

    public SavedForecastSnapshot {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(cutoffDate, "cutoffDate");
        Objects.requireNonNull(savedAt, "savedAt");
        Objects.requireNonNull(savedBy, "savedBy");
        Objects.requireNonNull(assumptions, "assumptions");
        Objects.requireNonNull(total, "total");
        Objects.requireNonNull(deviation, "deviation");
    }
}

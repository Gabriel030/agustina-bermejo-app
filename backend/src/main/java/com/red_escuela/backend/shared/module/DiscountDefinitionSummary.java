package com.red_escuela.backend.shared.module;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

public record DiscountDefinitionSummary(Long discountDefinitionId, String name, DiscountDefinitionKind kind, boolean archived,
                                        Optional<LocalDate> enrollmentWindowFrom, Optional<LocalDate> enrollmentWindowTo) {

    public DiscountDefinitionSummary {
        Objects.requireNonNull(discountDefinitionId, "discountDefinitionId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(enrollmentWindowFrom, "enrollmentWindowFrom");
        Objects.requireNonNull(enrollmentWindowTo, "enrollmentWindowTo");
    }

    public boolean windowContains(LocalDate from, LocalDate to) {
        boolean startsInside = enrollmentWindowFrom.map(windowStart -> !from.isBefore(windowStart)).orElse(true);
        boolean endsInside = enrollmentWindowTo.map(windowEnd -> !to.isAfter(windowEnd)).orElse(true);
        return startsInside && endsInside;
    }
}

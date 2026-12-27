package com.red_escuela.backend.shared.module;

import java.time.YearMonth;
import java.util.Objects;
import java.util.Optional;

public record DiscountGrantRequest(DiscountEnrollmentKind enrollmentKind, Long enrollmentId, Long discountDefinitionId, Optional<DiscountTerms> terms,
                                   Optional<YearMonth> fromPeriod, Optional<YearMonth> toPeriod, Optional<Integer> coveredInstallments, String reason) {

    public DiscountGrantRequest {
        Objects.requireNonNull(enrollmentKind, "enrollmentKind");
        Objects.requireNonNull(enrollmentId, "enrollmentId");
        Objects.requireNonNull(discountDefinitionId, "discountDefinitionId");
        Objects.requireNonNull(terms, "terms");
        Objects.requireNonNull(fromPeriod, "fromPeriod");
        Objects.requireNonNull(toPeriod, "toPeriod");
        Objects.requireNonNull(coveredInstallments, "coveredInstallments");
        Objects.requireNonNull(reason, "reason");
    }
}

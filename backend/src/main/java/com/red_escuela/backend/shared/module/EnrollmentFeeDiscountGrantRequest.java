package com.red_escuela.backend.shared.module;

import java.time.YearMonth;
import java.util.Objects;

public record EnrollmentFeeDiscountGrantRequest(DiscountEnrollmentKind enrollmentKind, Long enrollmentId, DiscountTerms terms, YearMonth period, String reason) {

    public EnrollmentFeeDiscountGrantRequest {
        Objects.requireNonNull(enrollmentKind, "enrollmentKind");
        Objects.requireNonNull(enrollmentId, "enrollmentId");
        Objects.requireNonNull(terms, "terms");
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(reason, "reason");
    }
}

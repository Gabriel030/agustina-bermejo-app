package com.red_escuela.backend.shared.module;

public interface DiscountGrantPort {

    DiscountGrantOutcome grant(DiscountGrantRequest request);

    DiscountGrantOutcome grantEnrollmentFeeDiscount(EnrollmentFeeDiscountGrantRequest request);
}

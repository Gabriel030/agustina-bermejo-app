package com.red_escuela.backend.enrollment.usecase.enrollmentfee;

public interface RevokeEnrollmentFeeExemptionUseCase {
    Long revoke(Long exemptionId, String notes);
}

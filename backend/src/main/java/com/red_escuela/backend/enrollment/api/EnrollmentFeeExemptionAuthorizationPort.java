package com.red_escuela.backend.enrollment.api;

public interface EnrollmentFeeExemptionAuthorizationPort {

    EnrollmentFeeExemptionRequestOutcome requestGrant(Long programEnrollmentId, Long templateId, int slot, String reason);

    EnrollmentFeeExemptionRequestOutcome requestRevocation(Long exemptionId, String notes);
}

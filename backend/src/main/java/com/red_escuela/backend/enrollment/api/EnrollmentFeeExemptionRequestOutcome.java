package com.red_escuela.backend.enrollment.api;

public record EnrollmentFeeExemptionRequestOutcome(Long exemptionId, Long authorizationRequestId) {

    public static EnrollmentFeeExemptionRequestOutcome processed(Long exemptionId) {
        return new EnrollmentFeeExemptionRequestOutcome(exemptionId, null);
    }

    public static EnrollmentFeeExemptionRequestOutcome awaitingAuthorization(Long authorizationRequestId) {
        return new EnrollmentFeeExemptionRequestOutcome(null, authorizationRequestId);
    }

    public boolean isAwaitingAuthorization() {
        return authorizationRequestId != null;
    }
}

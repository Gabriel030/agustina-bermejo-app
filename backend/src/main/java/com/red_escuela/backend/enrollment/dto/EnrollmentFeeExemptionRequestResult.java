package com.red_escuela.backend.enrollment.dto;

public record EnrollmentFeeExemptionRequestResult(Long exemptionId, Long authorizationRequestId) {

    public boolean isAwaitingAuthorization() {
        return authorizationRequestId != null;
    }
}

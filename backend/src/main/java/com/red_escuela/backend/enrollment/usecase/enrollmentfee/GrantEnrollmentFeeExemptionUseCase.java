package com.red_escuela.backend.enrollment.usecase.enrollmentfee;

import com.red_escuela.backend.enrollment.dto.EnrollmentFeeExemptionResponse;
import com.red_escuela.backend.enrollment.dto.GrantEnrollmentFeeExemptionRequest;

public interface GrantEnrollmentFeeExemptionUseCase {
    GrantEnrollmentFeeExemptionResult grant(Long programEnrollmentId, GrantEnrollmentFeeExemptionRequest request);

    record GrantEnrollmentFeeExemptionResult(EnrollmentFeeExemptionResponse exemption, Long authorizationRequestId) {
        public boolean isAwaitingAuthorization() {
            return authorizationRequestId != null;
        }
    }
}

package com.red_escuela.backend.enrollment.usecase.enrollmentfee;

import com.red_escuela.backend.enrollment.specialist.EnrollmentFeeExemptionRequester;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RevokeEnrollmentFeeExemptionService implements RevokeEnrollmentFeeExemptionUseCase {
    private final EnrollmentFeeExemptionRequester requester;

    public RevokeEnrollmentFeeExemptionService(EnrollmentFeeExemptionRequester requester) {
        this.requester = requester;
    }

    @Override
    public Long revoke(Long exemptionId, String notes) {
        return requester.requestRevocation(exemptionId, notes).authorizationRequestId();
    }
}

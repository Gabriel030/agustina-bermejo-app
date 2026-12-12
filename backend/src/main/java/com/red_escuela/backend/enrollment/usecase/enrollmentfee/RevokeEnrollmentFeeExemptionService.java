package com.red_escuela.backend.enrollment.usecase.enrollmentfee;

import com.red_escuela.backend.enrollment.api.EnrollmentFeeExemptionAuthorizationPort;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RevokeEnrollmentFeeExemptionService implements RevokeEnrollmentFeeExemptionUseCase {
    private final EnrollmentFeeExemptionAuthorizationPort authorizationPort;

    public RevokeEnrollmentFeeExemptionService(EnrollmentFeeExemptionAuthorizationPort authorizationPort) {
        this.authorizationPort = authorizationPort;
    }

    @Override
    public Long revoke(Long exemptionId, String notes) {
        return authorizationPort.requestRevocation(exemptionId, notes).authorizationRequestId();
    }
}

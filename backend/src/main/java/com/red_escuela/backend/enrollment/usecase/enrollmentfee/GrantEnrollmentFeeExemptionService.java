package com.red_escuela.backend.enrollment.usecase.enrollmentfee;

import com.red_escuela.backend.enrollment.api.EnrollmentFeeExemptionAuthorizationPort;
import com.red_escuela.backend.enrollment.api.EnrollmentFeeExemptionRequestOutcome;
import com.red_escuela.backend.enrollment.dto.GrantEnrollmentFeeExemptionRequest;
import com.red_escuela.backend.enrollment.service.EnrollmentFeeReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GrantEnrollmentFeeExemptionService implements GrantEnrollmentFeeExemptionUseCase {
    private final EnrollmentFeeExemptionAuthorizationPort authorizationPort;
    private final EnrollmentFeeReader feeReader;

    public GrantEnrollmentFeeExemptionService(EnrollmentFeeExemptionAuthorizationPort authorizationPort, EnrollmentFeeReader feeReader) {
        this.authorizationPort = authorizationPort;
        this.feeReader = feeReader;
    }

    @Override
    public GrantEnrollmentFeeExemptionResult grant(Long programEnrollmentId, GrantEnrollmentFeeExemptionRequest request) {
        EnrollmentFeeExemptionRequestOutcome outcome = authorizationPort.requestGrant(programEnrollmentId, request.templateId(), request.slot(), request.reason());
        if (outcome.isAwaitingAuthorization()) {
            return new GrantEnrollmentFeeExemptionResult(null, outcome.authorizationRequestId());
        }
        return new GrantEnrollmentFeeExemptionResult(feeReader.getExemption(outcome.exemptionId()), null);
    }
}

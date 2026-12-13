package com.red_escuela.backend.enrollment.usecase.enrollmentfee;

import com.red_escuela.backend.enrollment.dto.EnrollmentFeeExemptionRequestResult;
import com.red_escuela.backend.enrollment.dto.GrantEnrollmentFeeExemptionRequest;
import com.red_escuela.backend.enrollment.service.EnrollmentFeeReader;
import com.red_escuela.backend.enrollment.specialist.EnrollmentFeeExemptionRequester;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GrantEnrollmentFeeExemptionService implements GrantEnrollmentFeeExemptionUseCase {
    private final EnrollmentFeeExemptionRequester requester;
    private final EnrollmentFeeReader feeReader;

    public GrantEnrollmentFeeExemptionService(EnrollmentFeeExemptionRequester requester, EnrollmentFeeReader feeReader) {
        this.requester = requester;
        this.feeReader = feeReader;
    }

    @Override
    public GrantEnrollmentFeeExemptionResult grant(Long programEnrollmentId, GrantEnrollmentFeeExemptionRequest request) {
        EnrollmentFeeExemptionRequestResult outcome = requester.requestGrant(programEnrollmentId, request.templateId(), request.slot(), request.reason());
        if (outcome.isAwaitingAuthorization()) {
            return new GrantEnrollmentFeeExemptionResult(null, outcome.authorizationRequestId());
        }
        return new GrantEnrollmentFeeExemptionResult(feeReader.getExemption(outcome.exemptionId()), null);
    }
}

package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.enrollment.api.EnrollmentFeeExemptionAuthorizationPort;
import com.red_escuela.backend.enrollment.api.EnrollmentFeeExemptionRequestOutcome;
import com.red_escuela.backend.enrollment.dto.EnrollmentFeeExemptionRequestResult;
import org.springframework.stereotype.Service;

@Service
public class EnrollmentFeeExemptionRequester {
    private final EnrollmentFeeExemptionAuthorizationPort authorizationPort;

    public EnrollmentFeeExemptionRequester(EnrollmentFeeExemptionAuthorizationPort authorizationPort) {
        this.authorizationPort = authorizationPort;
    }

    public EnrollmentFeeExemptionRequestResult requestGrant(Long programEnrollmentId, Long templateId, int slot, String reason) {
        return resultOf(authorizationPort.requestGrant(programEnrollmentId, templateId, slot, reason));
    }

    public EnrollmentFeeExemptionRequestResult requestRevocation(Long exemptionId, String notes) {
        return resultOf(authorizationPort.requestRevocation(exemptionId, notes));
    }

    private EnrollmentFeeExemptionRequestResult resultOf(EnrollmentFeeExemptionRequestOutcome outcome) {
        return new EnrollmentFeeExemptionRequestResult(outcome.exemptionId(), outcome.authorizationRequestId());
    }
}

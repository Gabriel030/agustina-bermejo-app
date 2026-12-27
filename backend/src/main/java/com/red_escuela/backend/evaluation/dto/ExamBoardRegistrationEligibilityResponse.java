package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.DebtBlockDecision;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record ExamBoardRegistrationEligibilityResponse(
        boolean eligible,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) ExamBoardRegistrationBlockReason blockReason,
        int overdueDocuments,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Money overdueAmount,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime exceptionExpiresAt,
        boolean paymentUnderReview) {

    public static ExamBoardRegistrationEligibilityResponse from(DebtBlockDecision decision) {
        if (decision.allowed()) {
            return new ExamBoardRegistrationEligibilityResponse(true, null, 0, null, decision.exceptionExpiresAt(), false);
        }
        return new ExamBoardRegistrationEligibilityResponse(false, ExamBoardRegistrationBlockReason.DEBT, decision.overdueDocuments(),
                decision.overdueAmount(), null, decision.paymentUnderReview());
    }
}

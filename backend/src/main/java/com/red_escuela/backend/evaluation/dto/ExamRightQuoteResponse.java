package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.ExamRightQuote;
import com.red_escuela.backend.shared.module.ExamRightStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record ExamRightQuoteResponse(
        ExamRightStatus status,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate freeUntil,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Money amount,
        boolean blockedByOverdueDebt) {

    public static ExamRightQuoteResponse from(ExamRightQuote quote) {
        return new ExamRightQuoteResponse(quote.status(), quote.freeUntil(), quote.amount(), quote.blockedByOverdueDebt());
    }
}

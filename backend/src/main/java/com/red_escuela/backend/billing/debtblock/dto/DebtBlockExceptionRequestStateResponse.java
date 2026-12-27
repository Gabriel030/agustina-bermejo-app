package com.red_escuela.backend.billing.debtblock.dto;

import com.red_escuela.backend.billing.debtblock.domain.DebtBlockExceptionRequestState;
import com.red_escuela.backend.billing.debtblock.domain.DebtBlockExceptionRequestStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.time.LocalDateTime;

public record DebtBlockExceptionRequestStateResponse(DebtBlockExceptionRequestStatus status, @Schema(nullable = true) Instant requestedAt,
                                                     @Schema(nullable = true) LocalDateTime expiresAt, @Schema(nullable = true) String decisionReason) {

    public static DebtBlockExceptionRequestStateResponse from(DebtBlockExceptionRequestState state) {
        return new DebtBlockExceptionRequestStateResponse(state.status(), state.requestedAt(), state.expiresAt(), state.decisionReason());
    }
}

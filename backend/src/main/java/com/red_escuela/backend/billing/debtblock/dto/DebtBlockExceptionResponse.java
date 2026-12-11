package com.red_escuela.backend.billing.debtblock.dto;

import com.red_escuela.backend.billing.debtblock.domain.DebtBlockException;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record DebtBlockExceptionResponse(Long id, Long studentId, DebtBlockContext context, String reason, LocalDateTime grantedAt,
                                         @Schema(nullable = true) Long grantedById, @Schema(nullable = true) LocalDateTime revokedAt,
                                         @Schema(nullable = true) Long revokedById, @Schema(nullable = true) String revokeReason, boolean active) {

    public static DebtBlockExceptionResponse from(DebtBlockException exception) {
        return new DebtBlockExceptionResponse(exception.getId(), exception.getStudentId(), exception.getContext(), exception.getReason(),
                exception.getGrantedAt(), exception.getGrantedById(), exception.getRevokedAt(), exception.getRevokedById(), exception.getRevokeReason(),
                exception.isActive());
    }
}

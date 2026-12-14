package com.red_escuela.backend.billing.debtblock.dto;

import com.red_escuela.backend.billing.debtblock.domain.DebtBlockException;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Map;

public record DebtBlockExceptionResponse(Long id, Long studentId, DebtBlockContext context, @Schema(nullable = true) Long termId,
                                         @Schema(nullable = true) LocalDateTime expiresAt, @Schema(nullable = true) LocalDateTime expiredAt, String reason,
                                         LocalDateTime grantedAt, @Schema(nullable = true) Long grantedById, @Schema(nullable = true) String grantedByName,
                                         boolean grantedByDirector, @Schema(nullable = true) LocalDateTime revokedAt, @Schema(nullable = true) Long revokedById,
                                         @Schema(nullable = true) String revokedByName, @Schema(nullable = true) String revokeReason, boolean active) {

    public static DebtBlockExceptionResponse from(DebtBlockException exception, Map<Long, String> names, LocalDateTime now) {
        return new DebtBlockExceptionResponse(exception.getId(), exception.getStudentId(), exception.getContext(), exception.getTermId(), exception.getExpiresAt(),
                exception.getExpiredAt(), exception.getReason(), exception.getGrantedAt(), exception.getGrantedById(), nameOf(names, exception.getGrantedById()),
                exception.isGrantedByDirector(), exception.getRevokedAt(), exception.getRevokedById(), nameOf(names, exception.getRevokedById()),
                exception.getRevokeReason(), exception.isInEffectAt(now));
    }

    private static String nameOf(Map<Long, String> names, Long personId) {
        return personId == null ? null : names.get(personId);
    }
}

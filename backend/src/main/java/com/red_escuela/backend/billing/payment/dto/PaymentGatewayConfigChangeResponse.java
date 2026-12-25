package com.red_escuela.backend.billing.payment.dto;

import com.red_escuela.backend.billing.payment.domain.PaymentGatewayConfigChange;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Objects;

public record PaymentGatewayConfigChangeResponse(
        Long id,
        LocalDateTime changedAt,
        Long changedByPersonId,
        @Schema(nullable = true) String bankAliasBefore,
        @Schema(nullable = true) String bankAliasAfter,
        @Schema(nullable = true) String bankCbuBefore,
        @Schema(nullable = true) String bankCbuAfter,
        @Schema(nullable = true) String accountHolderBefore,
        @Schema(nullable = true) String accountHolderAfter,
        boolean qrChanged,
        boolean mpEnabledBefore,
        boolean mpEnabledAfter) {

    public static PaymentGatewayConfigChangeResponse from(PaymentGatewayConfigChange change) {
        boolean qrChanged = !Objects.equals(change.getQrImagePathBefore(), change.getQrImagePathAfter());
        return new PaymentGatewayConfigChangeResponse(
                change.getId(),
                change.getChangedAt(),
                change.getChangedByPersonId(),
                change.getBankAliasBefore(),
                change.getBankAliasAfter(),
                change.getBankCbuBefore(),
                change.getBankCbuAfter(),
                change.getAccountHolderBefore(),
                change.getAccountHolderAfter(),
                qrChanged,
                change.isMpEnabledBefore(),
                change.isMpEnabledAfter());
    }
}

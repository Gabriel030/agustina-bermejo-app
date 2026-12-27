package com.red_escuela.backend.crm.offer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.offer.domain.DiscountOfferStatus;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;

import java.time.LocalDateTime;

public record DiscountOfferResponse(
        Long id,
        Long studentId,
        @Schema(nullable = true) String studentName,
        DiscountBudgetCategory category,
        Long discountDefinitionId,
        String discountName,
        @Schema(nullable = true) Long programId,
        @Schema(nullable = true) Long courseId,
        int coveredInstallments,
        @Schema(nullable = true) Percentage termsPercent,
        @Schema(nullable = true) Money termsAmount,
        Money estimatedCost,
        boolean overBudget,
        @Schema(nullable = true) Money categoryBalance,
        DiscountOfferStatus status,
        boolean reservedAsException,
        @Schema(nullable = true) String decisionReason,
        Long requestedByPersonId,
        @Schema(nullable = true) String requestedByName,
        LocalDateTime requestedAt,
        @Schema(nullable = true) Long decidedByPersonId,
        @Schema(nullable = true) String decidedByName,
        @Schema(nullable = true) LocalDateTime decidedAt,
        @Schema(nullable = true) LocalDateTime expiresAt,
        @Schema(nullable = true) String grantFailureMessage,
        long version) {
}

package com.red_escuela.backend.crm.budget.dto;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryType;
import com.red_escuela.backend.shared.domain.Money;

import java.time.LocalDateTime;

public record DiscountBudgetEntryResponse(
        Long id,
        DiscountBudgetEntryType type,
        boolean exception,
        Money amount,
        String reason,
        Long createdByPersonId,
        String createdByName,
        LocalDateTime createdAt) {
}

package com.red_escuela.backend.crm.budget.specialist;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryType;
import com.red_escuela.backend.shared.domain.Money;

public record RecordDiscountBudgetEntryCommand(Long budgetId, DiscountBudgetEntryType type, Money amount,
                                               boolean exception, String reason, Long actorPersonId) {
}

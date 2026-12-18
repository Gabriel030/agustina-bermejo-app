package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.dto.DiscountBudgetEntryResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListDiscountBudgetEntriesUseCase {

    PageResponse<DiscountBudgetEntryResponse> listDiscountBudgetEntries(ListDiscountBudgetEntriesCommand command);
}

package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.dto.DiscountBudgetResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListDiscountBudgetsUseCase {

    PageResponse<DiscountBudgetResponse> listDiscountBudgets(ListDiscountBudgetsCommand command);
}

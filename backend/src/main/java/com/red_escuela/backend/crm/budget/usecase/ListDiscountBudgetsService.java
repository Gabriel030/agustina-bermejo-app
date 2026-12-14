package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.dto.DiscountBudgetResponse;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListDiscountBudgetsService implements ListDiscountBudgetsUseCase {

    private final DiscountBudgetReader reader;

    public ListDiscountBudgetsService(DiscountBudgetReader reader) {
        this.reader = reader;
    }

    @Override
    public PageResponse<DiscountBudgetResponse> listDiscountBudgets(ListDiscountBudgetsCommand command) {
        return reader.list(command.filter(), command.sort(), command.page(), command.size());
    }
}

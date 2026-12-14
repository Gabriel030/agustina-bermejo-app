package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.dto.DiscountBudgetEntryResponse;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListDiscountBudgetEntriesService implements ListDiscountBudgetEntriesUseCase {

    private final DiscountBudgetReader reader;

    public ListDiscountBudgetEntriesService(DiscountBudgetReader reader) {
        this.reader = reader;
    }

    @Override
    public PageResponse<DiscountBudgetEntryResponse> listDiscountBudgetEntries(ListDiscountBudgetEntriesCommand command) {
        return reader.listEntries(command.budgetId(), command.filter(), command.sort(), command.page(), command.size());
    }
}

package com.red_escuela.backend.billing.debtblock.usecase;

import com.red_escuela.backend.billing.debtblock.dto.DebtBlockRuleResponse;
import com.red_escuela.backend.billing.debtblock.service.DebtBlockRuleReader;
import com.red_escuela.backend.shared.UseCase;
import java.util.List;

@UseCase
public class ListDebtBlockRulesService implements ListDebtBlockRulesUseCase {

    private final DebtBlockRuleReader collaborator;

    public ListDebtBlockRulesService(DebtBlockRuleReader collaborator) {
        this.collaborator = collaborator;
    }

    @Override
    public List<DebtBlockRuleResponse> listDebtBlockRules() {
        return collaborator.readAll();
    }
}

package com.red_escuela.backend.billing.debtblock.usecase;

import com.red_escuela.backend.billing.debtblock.dto.ChangeDebtBlockRuleRequest;
import com.red_escuela.backend.billing.debtblock.dto.DebtBlockRuleResponse;
import com.red_escuela.backend.billing.debtblock.service.DebtBlockRuleChanger;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.module.DebtBlockContext;

@UseCase
public class ChangeDebtBlockRuleService implements ChangeDebtBlockRuleUseCase {

    private final DebtBlockRuleChanger collaborator;

    public ChangeDebtBlockRuleService(DebtBlockRuleChanger collaborator) {
        this.collaborator = collaborator;
    }

    @Override
    public DebtBlockRuleResponse changeDebtBlockRule(DebtBlockContext context, ChangeDebtBlockRuleRequest request) {
        return collaborator.change(context, request);
    }
}

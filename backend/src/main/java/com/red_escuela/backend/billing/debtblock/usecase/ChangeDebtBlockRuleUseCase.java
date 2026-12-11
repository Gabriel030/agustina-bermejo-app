package com.red_escuela.backend.billing.debtblock.usecase;

import com.red_escuela.backend.billing.debtblock.dto.ChangeDebtBlockRuleRequest;
import com.red_escuela.backend.billing.debtblock.dto.DebtBlockRuleResponse;
import com.red_escuela.backend.shared.module.DebtBlockContext;

public interface ChangeDebtBlockRuleUseCase {
    DebtBlockRuleResponse changeDebtBlockRule(DebtBlockContext context, ChangeDebtBlockRuleRequest request);
}

package com.red_escuela.backend.billing.debtblock.usecase;

import com.red_escuela.backend.billing.debtblock.dto.DebtBlockRuleResponse;
import java.util.List;

public interface ListDebtBlockRulesUseCase {
    List<DebtBlockRuleResponse> listDebtBlockRules();
}

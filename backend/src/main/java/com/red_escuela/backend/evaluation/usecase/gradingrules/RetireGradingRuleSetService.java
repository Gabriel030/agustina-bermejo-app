package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.specialist.GradingRuleSetRetirer;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RetireGradingRuleSetService implements RetireGradingRuleSetUseCase {

    private final GradingRuleSetRetirer retirer;

    public RetireGradingRuleSetService(GradingRuleSetRetirer retirer) {
        this.retirer = retirer;
    }

    @Override
    public GradingRuleSetDetailResponse retireGradingRuleSet(Long ruleSetId) {
        return retirer.retire(ruleSetId);
    }
}

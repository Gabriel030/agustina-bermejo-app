package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.specialist.GradingRuleSetCopier;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CopyGradingRuleSetService implements CopyGradingRuleSetUseCase {

    private final GradingRuleSetCopier copier;

    public CopyGradingRuleSetService(GradingRuleSetCopier copier) {
        this.copier = copier;
    }

    @Override
    public GradingRuleSetDetailResponse copyGradingRuleSet(Long ruleSetId) {
        return copier.copy(ruleSetId);
    }
}

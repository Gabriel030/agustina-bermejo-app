package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;

public interface CopyGradingRuleSetUseCase {
    GradingRuleSetDetailResponse copyGradingRuleSet(Long ruleSetId);
}

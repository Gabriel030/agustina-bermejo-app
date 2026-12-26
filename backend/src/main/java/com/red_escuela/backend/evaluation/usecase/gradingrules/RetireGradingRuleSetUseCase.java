package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;

public interface RetireGradingRuleSetUseCase {
    GradingRuleSetDetailResponse retireGradingRuleSet(Long ruleSetId);
}

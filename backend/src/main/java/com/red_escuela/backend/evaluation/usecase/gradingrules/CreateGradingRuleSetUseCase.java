package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.dto.CreateGradingRuleSetRequest;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;

public interface CreateGradingRuleSetUseCase {
    GradingRuleSetDetailResponse createGradingRuleSet(CreateGradingRuleSetRequest request);
}

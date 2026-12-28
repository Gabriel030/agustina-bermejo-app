package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.dto.GradingRuleSetFilter;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetSummaryResponse;

import java.util.List;

public interface ListGradingRuleSetsUseCase {
    List<GradingRuleSetSummaryResponse> listGradingRuleSets(GradingRuleSetFilter filter);
}

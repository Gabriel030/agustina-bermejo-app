package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.dto.SectionGradingRuleSetResponse;

public interface GetSectionGradingRuleSetUseCase {
    SectionGradingRuleSetResponse getSectionGradingRuleSet(GetSectionGradingRuleSetCommand command);
}

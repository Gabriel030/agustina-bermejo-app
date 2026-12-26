package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.specialist.GradingRuleSetReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetGradingRuleSetService implements GetGradingRuleSetUseCase {

    private final GradingRuleSetReader reader;

    public GetGradingRuleSetService(GradingRuleSetReader reader) {
        this.reader = reader;
    }

    @Override
    public GradingRuleSetDetailResponse getGradingRuleSet(Long ruleSetId) {
        return reader.get(ruleSetId);
    }
}

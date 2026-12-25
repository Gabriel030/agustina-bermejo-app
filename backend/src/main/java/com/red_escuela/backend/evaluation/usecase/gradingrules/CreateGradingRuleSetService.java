package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.dto.CreateGradingRuleSetRequest;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.specialist.GradingRuleSetCreator;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateGradingRuleSetService implements CreateGradingRuleSetUseCase {

    private final GradingRuleSetCreator creator;

    public CreateGradingRuleSetService(GradingRuleSetCreator creator) {
        this.creator = creator;
    }

    @Override
    public GradingRuleSetDetailResponse createGradingRuleSet(CreateGradingRuleSetRequest request) {
        return creator.create(request);
    }
}

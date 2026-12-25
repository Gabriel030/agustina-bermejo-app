package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.specialist.GradingRuleSetPublisher;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class PublishGradingRuleSetService implements PublishGradingRuleSetUseCase {

    private final GradingRuleSetPublisher publisher;

    public PublishGradingRuleSetService(GradingRuleSetPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public GradingRuleSetDetailResponse publishGradingRuleSet(Long ruleSetId) {
        return publisher.publish(ruleSetId);
    }
}

package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.specialist.GradingRuleSetDraftSaver;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class SaveGradingRuleSetDraftService implements SaveGradingRuleSetDraftUseCase {

    private final GradingRuleSetDraftSaver draftSaver;

    public SaveGradingRuleSetDraftService(GradingRuleSetDraftSaver draftSaver) {
        this.draftSaver = draftSaver;
    }

    @Override
    public GradingRuleSetDetailResponse saveGradingRuleSetDraft(SaveGradingRuleSetDraftCommand command) {
        return draftSaver.save(command.ruleSetId(), command.request());
    }
}

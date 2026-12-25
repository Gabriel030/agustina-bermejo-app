package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.dto.SectionGradingRuleSetResponse;
import com.red_escuela.backend.evaluation.specialist.SectionGradingRuleSetReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetSectionGradingRuleSetService implements GetSectionGradingRuleSetUseCase {

    private final SectionGradingRuleSetReader reader;

    public GetSectionGradingRuleSetService(SectionGradingRuleSetReader reader) {
        this.reader = reader;
    }

    @Override
    public SectionGradingRuleSetResponse getSectionGradingRuleSet(GetSectionGradingRuleSetCommand command) {
        return reader.readEffectiveRuleSet(command.kind().toSectionKind(), command.sectionId());
    }
}

package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.dto.GradingRuleSetFilter;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetSummaryResponse;

import java.util.List;

import com.red_escuela.backend.evaluation.specialist.GradingRuleSetReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListGradingRuleSetsService implements ListGradingRuleSetsUseCase {

    private final GradingRuleSetReader reader;

    public ListGradingRuleSetsService(GradingRuleSetReader reader) {
        this.reader = reader;
    }

    @Override
    public List<GradingRuleSetSummaryResponse> listGradingRuleSets(GradingRuleSetFilter filter) {
        return reader.list(filter);
    }
}

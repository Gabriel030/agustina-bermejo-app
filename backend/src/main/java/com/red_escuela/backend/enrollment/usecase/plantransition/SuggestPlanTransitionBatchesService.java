package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.enrollment.dto.PlanTransitionSuggestionSummary;
import com.red_escuela.backend.enrollment.specialist.ClosedPeriodDetector;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionSuggester;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class SuggestPlanTransitionBatchesService implements SuggestPlanTransitionBatchesUseCase {

    private final ClosedPeriodDetector closedPeriodDetector;
    private final PlanTransitionSuggester suggester;

    public SuggestPlanTransitionBatchesService(ClosedPeriodDetector closedPeriodDetector,
                                               PlanTransitionSuggester suggester) {
        this.closedPeriodDetector = closedPeriodDetector;
        this.suggester = suggester;
    }

    @Override
    public PlanTransitionSuggestionSummary suggestPlanTransitionBatches() {
        if (!closedPeriodDetector.hasPeriodClosedRecently()) {
            return PlanTransitionSuggestionSummary.none();
        }
        return suggester.suggestForEveryPublishedMapping();
    }
}

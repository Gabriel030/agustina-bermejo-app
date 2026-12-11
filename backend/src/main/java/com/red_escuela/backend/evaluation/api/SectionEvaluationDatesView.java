package com.red_escuela.backend.evaluation.api;

import java.util.List;

public record SectionEvaluationDatesView(boolean published, List<EvaluationDateView> dates) {

    public static SectionEvaluationDatesView unpublished() {
        return new SectionEvaluationDatesView(false, List.of());
    }
}

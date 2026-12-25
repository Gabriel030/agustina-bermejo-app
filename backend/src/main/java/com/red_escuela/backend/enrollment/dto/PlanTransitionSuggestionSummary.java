package com.red_escuela.backend.enrollment.dto;

public record PlanTransitionSuggestionSummary(int created, int recalculated, int skippedInProgress, int withoutCandidates,
                                              int failed) {

    public static PlanTransitionSuggestionSummary none() {
        return new PlanTransitionSuggestionSummary(0, 0, 0, 0, 0);
    }
}

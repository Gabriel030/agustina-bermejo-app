package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.enrollment.policy.TransitionCategory;
import com.red_escuela.backend.enrollment.policy.TransitionVerdict;

public record ListPlanTransitionCandidatesCommand(Long batchId, Long cohortId, Integer entryYear,
                                                  TransitionCategory category, TransitionVerdict verdict, int page,
                                                  int size) {
}

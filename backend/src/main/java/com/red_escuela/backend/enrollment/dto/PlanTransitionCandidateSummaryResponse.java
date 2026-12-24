package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.plantransition.PlanTransitionDecision;
import com.red_escuela.backend.enrollment.policy.PlanTransitionRecommendation;
import com.red_escuela.backend.enrollment.policy.TransitionVerdict;
import java.util.List;

public record PlanTransitionCandidateSummaryResponse(Long id, Long programEnrollmentId, String studentName,
                                                     Long cohortId, String cohortCode, Integer entryYear,
                                                     PlanTransitionCategoryResponse principalCategory,
                                                     List<PlanTransitionCategoryResponse> categories,
                                                     TransitionVerdict verdict,
                                                     PlanTransitionRecommendation recommendation,
                                                     String recommendationReason, PlanTransitionDecision decision) {
}

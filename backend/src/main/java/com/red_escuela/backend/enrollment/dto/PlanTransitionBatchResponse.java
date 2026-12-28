package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatchStatus;
import java.time.LocalDateTime;
import java.util.List;

public record PlanTransitionBatchResponse(Long id, Long fromPlanId, Long toPlanId, Long mappingId,
                                          PlanTransitionBatchStatus status, LocalDateTime createdAt,
                                          LocalDateTime previewedAt, String notes, long candidateCount,
                                          List<PlanTransitionCategoryCountResponse> countsByCategory,
                                          List<PlanTransitionCategoryCountResponse> countsByPrincipalCategory,
                                          List<PlanTransitionRecommendationCountResponse> countsByRecommendation,
                                          List<PlanTransitionDecisionCountResponse> countsByDecision,
                                          Long submittedById, LocalDateTime submittedAt,
                                          Long approvedById, LocalDateTime approvedAt,
                                          LocalDateTime returnedAt, String returnedNotes) {
}

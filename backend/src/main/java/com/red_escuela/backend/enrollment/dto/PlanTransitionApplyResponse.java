package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatchStatus;

public record PlanTransitionApplyResponse(Long batchId, PlanTransitionBatchStatus status, int appliedCount,
                                          int skippedStaleCount, int failedCount) {
}

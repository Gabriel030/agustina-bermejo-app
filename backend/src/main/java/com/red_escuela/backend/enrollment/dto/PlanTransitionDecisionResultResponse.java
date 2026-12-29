package com.red_escuela.backend.enrollment.dto;

public record PlanTransitionDecisionResultResponse(int updatedCount, int skippedBlockedCount,
                                                   PlanTransitionBatchResponse batch) {
}

package com.red_escuela.backend.enrollment.usecase.plantransition;

public record CreatePlanTransitionBatchCommand(Long fromPlanId, Long toPlanId, String notes) {
}

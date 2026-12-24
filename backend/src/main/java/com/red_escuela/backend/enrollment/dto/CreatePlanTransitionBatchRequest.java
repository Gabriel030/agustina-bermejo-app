package com.red_escuela.backend.enrollment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreatePlanTransitionBatchRequest(@NotNull Long fromPlanId, @NotNull Long toPlanId,
                                               @Size(max = 1000) String notes) {
}

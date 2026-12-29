package com.red_escuela.backend.enrollment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReturnPlanTransitionBatchRequest(@NotBlank @Size(max = 1000) String notes) {
}

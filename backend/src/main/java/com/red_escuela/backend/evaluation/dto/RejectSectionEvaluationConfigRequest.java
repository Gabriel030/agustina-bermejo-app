package com.red_escuela.backend.evaluation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectSectionEvaluationConfigRequest(@NotBlank @Size(min = 10) String reason) {
}

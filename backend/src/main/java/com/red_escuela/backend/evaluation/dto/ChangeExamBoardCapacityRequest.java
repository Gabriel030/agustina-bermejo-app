package com.red_escuela.backend.evaluation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;

public record ChangeExamBoardCapacityRequest(@Schema(nullable = true) @Positive Integer capacity) {
}

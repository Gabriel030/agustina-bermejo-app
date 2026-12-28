package com.red_escuela.backend.evaluation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ReplaceExamBoardTribunalRequest(
        @NotNull Long presidentInstructorId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) List<@NotNull Long> memberInstructorIds) {
}

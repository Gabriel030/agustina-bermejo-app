package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.entity.ExamBoardDefaultPresidentMode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateExamBoardSettingsRequest(
        @NotNull @Min(0) @Max(60) Integer registrationClosesDaysBefore,
        @NotNull ExamBoardDefaultPresidentMode defaultPresidentMode) {
}

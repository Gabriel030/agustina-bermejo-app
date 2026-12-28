package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.shared.domain.Grade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CorrectExamBoardFinalGradeRequest(@NotNull Grade newScore, @NotBlank @Size(max = 500) String reason) {
}

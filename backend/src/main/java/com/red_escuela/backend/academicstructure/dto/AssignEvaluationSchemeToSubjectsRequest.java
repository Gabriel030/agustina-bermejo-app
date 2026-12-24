package com.red_escuela.backend.academicstructure.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record AssignEvaluationSchemeToSubjectsRequest(
        @NotEmpty @Size(max = 200) List<@NotNull Long> subjectIds,
        @NotNull Long evaluationSchemeId) {
}

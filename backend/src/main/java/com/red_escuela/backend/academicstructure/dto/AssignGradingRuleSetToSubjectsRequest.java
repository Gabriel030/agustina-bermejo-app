package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record AssignGradingRuleSetToSubjectsRequest(
        @NotEmpty @Size(max = 200) List<@NotNull Long> subjectIds,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) Long gradingRuleSetId) {
}

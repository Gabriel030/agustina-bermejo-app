package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.PlanCorrectionType;
import com.red_escuela.backend.academicstructure.domain.RequirementType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.red_escuela.backend.shared.domain.Grade;

public record PlanCorrectionRequest(
        @NotNull PlanCorrectionType type,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long targetId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long relatedProgramSubjectId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) RequirementType requirementType,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Grade minGrade,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) UpdateProgramSubjectRequest subjectChange,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) CreateProgramSubjectRequest newSubject,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer minRequired,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer maxAllowed,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 500) String reason,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String fingerprint) {
}

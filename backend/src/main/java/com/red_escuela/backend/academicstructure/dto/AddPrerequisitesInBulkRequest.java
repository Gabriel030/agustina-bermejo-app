package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.RequirementType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import com.red_escuela.backend.shared.domain.Grade;
import java.util.List;

public record AddPrerequisitesInBulkRequest(
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) List<@NotNull Long> prerequisiteProgramSubjectIds,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Positive Integer curricularYear,
        @NotNull RequirementType requirementType,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) RequirementType examRequirementType,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) RequirementType promotionRequirementType,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Grade minGrade,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes) {
}

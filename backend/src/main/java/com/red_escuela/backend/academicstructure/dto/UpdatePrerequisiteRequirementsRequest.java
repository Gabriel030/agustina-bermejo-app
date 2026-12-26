package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.RequirementType;
import jakarta.validation.constraints.NotNull;

public record UpdatePrerequisiteRequirementsRequest(
        @NotNull RequirementType requirementType,
        @NotNull RequirementType examRequirementType,
        @NotNull RequirementType promotionRequirementType) {
}

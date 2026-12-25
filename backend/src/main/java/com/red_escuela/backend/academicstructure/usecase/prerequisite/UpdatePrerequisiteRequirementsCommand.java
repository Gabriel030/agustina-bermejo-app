package com.red_escuela.backend.academicstructure.usecase.prerequisite;

import com.red_escuela.backend.academicstructure.dto.UpdatePrerequisiteRequirementsRequest;

public record UpdatePrerequisiteRequirementsCommand(Long prerequisiteId, UpdatePrerequisiteRequirementsRequest request) {
}

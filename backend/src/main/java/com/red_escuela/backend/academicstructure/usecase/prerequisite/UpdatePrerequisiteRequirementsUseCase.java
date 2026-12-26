package com.red_escuela.backend.academicstructure.usecase.prerequisite;

import com.red_escuela.backend.academicstructure.dto.PrerequisiteResponse;

public interface UpdatePrerequisiteRequirementsUseCase {
    PrerequisiteResponse updatePrerequisiteRequirements(UpdatePrerequisiteRequirementsCommand command);
}

package com.red_escuela.backend.academicstructure.usecase.prerequisite;

import com.red_escuela.backend.academicstructure.dto.PrerequisiteResponse;
import com.red_escuela.backend.academicstructure.service.PrerequisiteRequirementsUpdater;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdatePrerequisiteRequirementsService implements UpdatePrerequisiteRequirementsUseCase {

    private final PrerequisiteRequirementsUpdater requirementsUpdater;

    public UpdatePrerequisiteRequirementsService(PrerequisiteRequirementsUpdater requirementsUpdater) {
        this.requirementsUpdater = requirementsUpdater;
    }

    @Override
    public PrerequisiteResponse updatePrerequisiteRequirements(UpdatePrerequisiteRequirementsCommand command) {
        return requirementsUpdater.update(command.prerequisiteId(), command.request());
    }
}

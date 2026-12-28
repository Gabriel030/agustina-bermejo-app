package com.red_escuela.backend.academicstructure.usecase.prerequisite;

import com.red_escuela.backend.academicstructure.dto.BulkPrerequisiteResponse;
import com.red_escuela.backend.academicstructure.service.PrerequisiteBatchCreator;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class AddPrerequisitesInBulkService implements AddPrerequisitesInBulkUseCase {

    private final PrerequisiteBatchCreator batchCreator;

    public AddPrerequisitesInBulkService(PrerequisiteBatchCreator batchCreator) {
        this.batchCreator = batchCreator;
    }

    @Override
    public BulkPrerequisiteResponse addPrerequisitesInBulk(AddPrerequisitesInBulkCommand command) {
        return batchCreator.create(command.programSubjectId(), command.request());
    }
}

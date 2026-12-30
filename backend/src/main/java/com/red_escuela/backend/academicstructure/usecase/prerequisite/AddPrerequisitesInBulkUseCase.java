package com.red_escuela.backend.academicstructure.usecase.prerequisite;

import com.red_escuela.backend.academicstructure.dto.BulkPrerequisiteResponse;

public interface AddPrerequisitesInBulkUseCase {
    BulkPrerequisiteResponse addPrerequisitesInBulk(AddPrerequisitesInBulkCommand command);
}

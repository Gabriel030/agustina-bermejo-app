package com.red_escuela.backend.academicstructure.usecase.prerequisite;

import com.red_escuela.backend.academicstructure.dto.AddPrerequisitesInBulkRequest;

public record AddPrerequisitesInBulkCommand(Long programSubjectId, AddPrerequisitesInBulkRequest request) {
}

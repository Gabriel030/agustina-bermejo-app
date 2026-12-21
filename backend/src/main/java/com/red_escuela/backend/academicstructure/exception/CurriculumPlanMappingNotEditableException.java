package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CurriculumPlanMappingNotEditableException extends ConflictException {
    public CurriculumPlanMappingNotEditableException(Long mappingId) {
        super("El mapeo " + mappingId + " ya no es un borrador: armá una versión nueva");
    }
}

package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CurriculumPlanMappingInvalidException extends ConflictException {
    public CurriculumPlanMappingInvalidException(Long mappingId, int errorCount) {
        super("El mapeo " + mappingId + " tiene " + errorCount + " errores de validación");
    }
}

package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class CurriculumPlanMappingNotFoundException extends NotFoundException {
    public CurriculumPlanMappingNotFoundException(Long mappingId) {
        super("Mapeo entre planes no encontrado: " + mappingId);
    }
}

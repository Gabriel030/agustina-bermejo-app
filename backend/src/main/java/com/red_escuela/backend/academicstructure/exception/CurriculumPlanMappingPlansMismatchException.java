package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class CurriculumPlanMappingPlansMismatchException extends BadRequestException {
    public CurriculumPlanMappingPlansMismatchException(Long fromPlanId, Long toPlanId) {
        super("El plan " + fromPlanId + " no es una versión anterior del plan " + toPlanId + " de la misma carrera");
    }
}

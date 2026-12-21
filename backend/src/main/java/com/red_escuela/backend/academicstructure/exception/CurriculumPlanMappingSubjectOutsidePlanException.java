package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class CurriculumPlanMappingSubjectOutsidePlanException extends BadRequestException {
    public CurriculumPlanMappingSubjectOutsidePlanException(Long subjectId, Long planId) {
        super("La materia " + subjectId + " no está en el plan " + planId);
    }
}

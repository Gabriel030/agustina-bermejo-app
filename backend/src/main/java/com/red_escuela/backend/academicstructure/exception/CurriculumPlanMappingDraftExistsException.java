package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CurriculumPlanMappingDraftExistsException extends ConflictException {
    public CurriculumPlanMappingDraftExistsException(Long fromPlanId, Long toPlanId) {
        super("Ya hay un borrador de mapeo del plan " + fromPlanId + " al plan " + toPlanId);
    }
}

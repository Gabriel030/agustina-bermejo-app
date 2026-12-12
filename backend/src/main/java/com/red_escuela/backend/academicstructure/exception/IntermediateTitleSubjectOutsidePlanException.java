package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

import java.util.Collection;

public class IntermediateTitleSubjectOutsidePlanException extends UnprocessableEntityException {
    public IntermediateTitleSubjectOutsidePlanException(Long planId, Collection<Long> programSubjectIds) {
        super("Las materias " + programSubjectIds + " no pertenecen al plan de estudios " + planId);
    }
}

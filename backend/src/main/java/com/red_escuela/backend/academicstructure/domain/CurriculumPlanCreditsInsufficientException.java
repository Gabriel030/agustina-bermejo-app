package com.red_escuela.backend.academicstructure.domain;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CurriculumPlanCreditsInsufficientException extends ConflictException {
    public CurriculumPlanCreditsInsufficientException(Long planId, int availableCredits, int requiredCredits) {
        super("Las materias del plan de estudios " + planId + " suman " + availableCredits + " créditos y el plan exige "
                + requiredCredits + ": faltan " + (requiredCredits - availableCredits) + " para poder activarlo");
    }
}

package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class PlanCorrectionInvalidException extends BadRequestException {
    private PlanCorrectionInvalidException(String message) {
        super(message);
    }

    public static PlanCorrectionInvalidException missingField(String field) {
        return new PlanCorrectionInvalidException("La corrección necesita el campo " + field);
    }

    public static PlanCorrectionInvalidException reasonTooShort(int minimum) {
        return new PlanCorrectionInvalidException("El motivo de la corrección necesita al menos " + minimum + " caracteres");
    }

    public static PlanCorrectionInvalidException targetOutsidePlan(Long targetId, Long planId) {
        return new PlanCorrectionInvalidException(
                "El elemento " + targetId + " no pertenece al plan de estudios " + planId);
    }
}

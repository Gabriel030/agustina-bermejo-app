package com.red_escuela.backend.billing.pricing.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CourseEditionWithOwnPriceException extends ConflictException {
    public CourseEditionWithOwnPriceException() {
        super("La comisión tiene precio propio con historial y no se puede borrar.");
    }
}

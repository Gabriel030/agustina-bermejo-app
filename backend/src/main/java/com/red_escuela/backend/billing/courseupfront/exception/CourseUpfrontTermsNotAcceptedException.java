package com.red_escuela.backend.billing.courseupfront.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CourseUpfrontTermsNotAcceptedException extends ConflictException {
    public CourseUpfrontTermsNotAcceptedException() {
        super("Antes de pagar el curso hay que aceptar la condición del pago único");
    }
}

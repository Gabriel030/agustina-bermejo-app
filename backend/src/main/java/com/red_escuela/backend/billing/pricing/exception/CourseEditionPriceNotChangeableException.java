package com.red_escuela.backend.billing.pricing.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CourseEditionPriceNotChangeableException extends ConflictException {
    public CourseEditionPriceNotChangeableException(String reason) {
        super(reason);
    }
}

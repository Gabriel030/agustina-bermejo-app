package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CourseWithdrawalAlreadyRequestedException extends ConflictException {
    public CourseWithdrawalAlreadyRequestedException(Long courseEnrollmentId) {
        super("La matriculación " + courseEnrollmentId + " ya tiene un pedido de baja pendiente");
    }
}

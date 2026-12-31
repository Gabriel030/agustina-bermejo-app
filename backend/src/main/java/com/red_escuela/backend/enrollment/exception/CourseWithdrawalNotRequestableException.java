package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CourseWithdrawalNotRequestableException extends ConflictException {
    public CourseWithdrawalNotRequestableException(Long courseEnrollmentId) {
        super("La matriculación " + courseEnrollmentId + " no admite pedir la baja");
    }
}

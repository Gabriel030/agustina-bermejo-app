package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CourseWithdrawalRequestAlreadyResolvedException extends ConflictException {
    public CourseWithdrawalRequestAlreadyResolvedException(Long id) {
        super("El pedido de baja " + id + " ya fue resuelto");
    }
}

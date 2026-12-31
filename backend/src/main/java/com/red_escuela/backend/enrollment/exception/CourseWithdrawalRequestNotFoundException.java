package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class CourseWithdrawalRequestNotFoundException extends NotFoundException {
    public CourseWithdrawalRequestNotFoundException(Long id) {
        super("No existe el pedido de baja " + id);
    }
}

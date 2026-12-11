package com.red_escuela.backend.billing.debtblock.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class DebtBlockStudentNotFoundException extends NotFoundException {

    public DebtBlockStudentNotFoundException(Long studentId) {
        super("No existe el alumno " + studentId);
    }
}

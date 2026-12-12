package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class ProspectNotFoundException extends NotFoundException {
    public ProspectNotFoundException(Long studentId) {
        super("No existe el interesado " + studentId);
    }
}

package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class AbsenceTypeNotFoundException extends NotFoundException {
    public AbsenceTypeNotFoundException(Long id) {
        super("Tipo de inasistencia no encontrado: " + id);
    }
}

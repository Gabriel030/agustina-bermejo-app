package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class AbsenceTypeInactiveException extends ConflictException {
    public AbsenceTypeInactiveException(String name) {
        super("El tipo de inasistencia «" + name + "» está desactivado y no se puede asignar");
    }
}

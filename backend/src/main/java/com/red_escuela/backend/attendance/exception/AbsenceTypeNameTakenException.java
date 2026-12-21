package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class AbsenceTypeNameTakenException extends ConflictException {
    public AbsenceTypeNameTakenException(String name) {
        super("Ya existe un tipo de inasistencia llamado «" + name + "»");
    }
}

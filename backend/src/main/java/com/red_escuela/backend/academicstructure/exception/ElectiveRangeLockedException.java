package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ElectiveRangeLockedException extends ConflictException {
    public ElectiveRangeLockedException(Long programId, int studentCount) {
        super("La carrera " + programId + " tiene " + studentCount
                + " alumnos cursando: los grupos electivos solo se cambian con una corrección del plan");
    }
}

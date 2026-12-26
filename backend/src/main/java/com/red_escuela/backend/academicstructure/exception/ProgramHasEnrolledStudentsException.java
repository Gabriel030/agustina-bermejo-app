package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ProgramHasEnrolledStudentsException extends ConflictException {
    public ProgramHasEnrolledStudentsException(Long programId, int studentCount) {
        super("La carrera " + programId + " tiene " + studentCount + " alumnos cursando: para desactivarla hace falta un motivo");
    }
}

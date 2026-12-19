package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class AttendanceNotAbsenceException extends UnprocessableEntityException {
    public AttendanceNotAbsenceException() {
        super("Solo se puede asignar un tipo de inasistencia a una inasistencia registrada");
    }
}

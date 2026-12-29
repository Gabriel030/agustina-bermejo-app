package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class AttendanceJustificationNotDecidedException extends ConflictException {
    public AttendanceJustificationNotDecidedException(Long id) {
        super("La asistencia " + id + " no tiene una justificación resuelta para revertir");
    }
}

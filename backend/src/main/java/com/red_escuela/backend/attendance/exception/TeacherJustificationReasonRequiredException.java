package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class TeacherJustificationReasonRequiredException extends UnprocessableEntityException {
    public TeacherJustificationReasonRequiredException() {
        super("Hay que indicar el motivo para justificar la inasistencia del docente");
    }
}

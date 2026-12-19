package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class TeacherJustificationReasonTooLongException extends UnprocessableEntityException {
    public TeacherJustificationReasonTooLongException(int maxLength) {
        super("El motivo no puede superar los " + maxLength + " caracteres");
    }
}

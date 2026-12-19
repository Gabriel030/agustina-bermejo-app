package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class InvalidClassHourMinutesException extends UnprocessableEntityException {
    public InvalidClassHourMinutesException(int min, int max) {
        super("La hora cátedra debe durar entre " + min + " y " + max + " minutos");
    }
}

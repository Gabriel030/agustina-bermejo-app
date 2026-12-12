package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class ClassSessionObservationsTooLongException extends UnprocessableEntityException {
    public ClassSessionObservationsTooLongException(int maxLength) {
        super("Las observaciones no pueden superar los " + maxLength + " caracteres");
    }
}

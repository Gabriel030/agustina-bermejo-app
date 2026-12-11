package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class ClassSessionTopicTooLongException extends UnprocessableEntityException {
    public ClassSessionTopicTooLongException(int maxLength) {
        super("El tema no puede superar los " + maxLength + " caracteres");
    }
}

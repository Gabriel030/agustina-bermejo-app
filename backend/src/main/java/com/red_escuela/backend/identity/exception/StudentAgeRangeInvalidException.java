package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class StudentAgeRangeInvalidException extends BadRequestException {
    public StudentAgeRangeInvalidException(Integer ageFrom, Integer ageTo) {
        super("El rango de edad desde " + ageFrom + " hasta " + ageTo + " no es válido");
    }
}

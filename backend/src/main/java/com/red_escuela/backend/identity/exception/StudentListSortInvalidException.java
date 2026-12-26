package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class StudentListSortInvalidException extends BadRequestException {
    public StudentListSortInvalidException(String sort) {
        super("El orden '" + sort + "' no es válido para este listado");
    }
}

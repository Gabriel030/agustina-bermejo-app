package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class ProspectListSortInvalidException extends BadRequestException {
    public ProspectListSortInvalidException(String sort) {
        super("El orden '" + sort + "' no es válido para este listado");
    }
}

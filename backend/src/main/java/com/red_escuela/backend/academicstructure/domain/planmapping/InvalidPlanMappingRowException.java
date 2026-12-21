package com.red_escuela.backend.academicstructure.domain.planmapping;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class InvalidPlanMappingRowException extends BadRequestException {
    public InvalidPlanMappingRowException(String detail) {
        super("Fila de mapeo inválida: " + detail);
    }
}

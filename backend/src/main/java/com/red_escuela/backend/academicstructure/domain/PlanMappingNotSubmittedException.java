package com.red_escuela.backend.academicstructure.domain;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PlanMappingNotSubmittedException extends ConflictException {
    public PlanMappingNotSubmittedException(Long mappingId) {
        super("El mapeo " + mappingId + " no está enviado al Director: Administración tiene que enviarlo antes");
    }
}

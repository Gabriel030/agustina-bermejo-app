package com.red_escuela.backend.academicstructure.domain;

import com.red_escuela.backend.shared.exception.ForbiddenException;

public class PlanMappingNotSegregatedException extends ForbiddenException {
    public PlanMappingNotSegregatedException(Long mappingId) {
        super("Quien envió el mapeo " + mappingId + " no puede publicarlo: lo tiene que publicar otra persona");
    }
}

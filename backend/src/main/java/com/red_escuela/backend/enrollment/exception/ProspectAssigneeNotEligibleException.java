package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class ProspectAssigneeNotEligibleException extends BadRequestException {
    public ProspectAssigneeNotEligibleException(Long personId) {
        super("La persona " + personId + " no puede ser responsable de un interesado");
    }
}

package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PlanHasOpenTransferBatchException extends ConflictException {
    public PlanHasOpenTransferBatchException(Long planId) {
        super("El plan " + planId + " tiene un lote de pase en firma: no se puede corregir hasta que se aplique o se cancele");
    }
}

package com.red_escuela.backend.crm.collection.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CollectionCaseStaleException extends ConflictException {

    public CollectionCaseStaleException() {
        super("El caso de cobranza cambió desde que se abrió");
    }
}

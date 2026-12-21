package com.red_escuela.backend.crm.collection.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CollectionCaseAlreadyAssignedException extends ConflictException {

    public CollectionCaseAlreadyAssignedException() {
        super("El caso ya tiene responsable");
    }
}

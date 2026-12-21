package com.red_escuela.backend.crm.collection.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class CollectionAssigneeNotEligibleException extends UnprocessableEntityException {

    public CollectionAssigneeNotEligibleException() {
        super("La persona elegida no puede ser responsable de un caso de cobranza");
    }
}

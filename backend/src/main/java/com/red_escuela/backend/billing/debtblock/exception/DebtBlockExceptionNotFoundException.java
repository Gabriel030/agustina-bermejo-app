package com.red_escuela.backend.billing.debtblock.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class DebtBlockExceptionNotFoundException extends NotFoundException {

    public DebtBlockExceptionNotFoundException(Long id) {
        super("No existe la habilitación " + id);
    }
}

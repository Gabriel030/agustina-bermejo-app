package com.red_escuela.backend.crm.budget.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class DiscountBudgetSortInvalidException extends BadRequestException {

    public DiscountBudgetSortInvalidException(String sort) {
        super("El orden '" + sort + "' no es válido para este listado");
    }
}

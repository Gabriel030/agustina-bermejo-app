package com.red_escuela.backend.reports.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class ReportSignatoryNotAvailableException extends UnprocessableEntityException {

    public ReportSignatoryNotAvailableException() {
        super("El firmante elegido no existe o está inactivo");
    }
}

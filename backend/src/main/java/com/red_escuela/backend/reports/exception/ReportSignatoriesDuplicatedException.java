package com.red_escuela.backend.reports.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class ReportSignatoriesDuplicatedException extends UnprocessableEntityException {

    public ReportSignatoriesDuplicatedException() {
        super("El firmante 1 y el firmante 2 deben ser personas distintas");
    }
}

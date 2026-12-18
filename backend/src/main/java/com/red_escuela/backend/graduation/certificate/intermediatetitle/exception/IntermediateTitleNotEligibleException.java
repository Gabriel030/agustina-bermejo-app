package com.red_escuela.backend.graduation.certificate.intermediatetitle.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class IntermediateTitleNotEligibleException extends UnprocessableEntityException implements ReportsErrorCode {

    public IntermediateTitleNotEligibleException() {
        super("El alumno todavía no cumple los requisitos de este título intermedio");
    }
}

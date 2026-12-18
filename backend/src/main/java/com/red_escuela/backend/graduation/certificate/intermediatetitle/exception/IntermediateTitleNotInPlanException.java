package com.red_escuela.backend.graduation.certificate.intermediatetitle.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class IntermediateTitleNotInPlanException extends UnprocessableEntityException implements ReportsErrorCode {

    public IntermediateTitleNotInPlanException() {
        super("El título intermedio no existe en el plan de esta matrícula");
    }
}

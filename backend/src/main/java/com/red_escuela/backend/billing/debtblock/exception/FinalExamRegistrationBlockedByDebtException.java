package com.red_escuela.backend.billing.debtblock.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class FinalExamRegistrationBlockedByDebtException extends ConflictException {

    public FinalExamRegistrationBlockedByDebtException(Long studentId, int overdueDocuments, int allowedOverdueDocuments) {
        super("El alumno " + studentId + " tiene " + overdueDocuments + " documentos vencidos y el máximo para rendir finales es " + allowedOverdueDocuments);
    }
}

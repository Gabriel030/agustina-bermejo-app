package com.red_escuela.backend.billing.examdebtcap.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ExamRegistrationBlockedByDebtException extends ConflictException {

    public ExamRegistrationBlockedByDebtException(Long studentId, int overdueInstallments, int maxOverdueInstallments) {
        super("El alumno " + studentId + " tiene " + overdueInstallments + " cuotas vencidas y el tope para inscribirse a mesas es " + maxOverdueInstallments);
    }
}

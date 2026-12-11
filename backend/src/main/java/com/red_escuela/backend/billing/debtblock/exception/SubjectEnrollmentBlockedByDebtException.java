package com.red_escuela.backend.billing.debtblock.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class SubjectEnrollmentBlockedByDebtException extends ConflictException {

    public SubjectEnrollmentBlockedByDebtException(Long studentId, int overdueDocuments, int allowedOverdueDocuments) {
        super("El alumno " + studentId + " tiene " + overdueDocuments + " documentos vencidos y el máximo para anotarse a materias es " + allowedOverdueDocuments);
    }
}

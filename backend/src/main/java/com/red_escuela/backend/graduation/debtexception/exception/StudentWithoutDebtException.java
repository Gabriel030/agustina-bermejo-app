package com.red_escuela.backend.graduation.debtexception.exception;

import com.red_escuela.backend.shared.exception.ConflictException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class StudentWithoutDebtException extends ConflictException implements ReportsErrorCode {

    public StudentWithoutDebtException() {
        super("La excepción por deuda solo se puede emitir a un alumno con deuda");
    }
}

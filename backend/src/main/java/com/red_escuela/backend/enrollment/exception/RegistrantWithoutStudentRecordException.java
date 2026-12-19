package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class RegistrantWithoutStudentRecordException extends UnprocessableEntityException {
    public RegistrantWithoutStudentRecordException(Long registrantId) {
        super("El inscripto " + registrantId + " no tiene ficha de alumno para verificar el correo");
    }
}

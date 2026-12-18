package com.red_escuela.backend.graduation.certificate.intermediatetitle.exception;

import com.red_escuela.backend.shared.exception.ConflictException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class IntermediateTitleCertificateNotRevocableException extends ConflictException implements ReportsErrorCode {

    public IntermediateTitleCertificateNotRevocableException() {
        super("El certificado ya está revocado");
    }
}

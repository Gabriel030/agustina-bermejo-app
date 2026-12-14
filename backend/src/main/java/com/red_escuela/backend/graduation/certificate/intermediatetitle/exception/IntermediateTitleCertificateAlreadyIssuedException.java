package com.red_escuela.backend.graduation.certificate.intermediatetitle.exception;

import com.red_escuela.backend.shared.exception.ConflictException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class IntermediateTitleCertificateAlreadyIssuedException extends ConflictException implements ReportsErrorCode {

    public IntermediateTitleCertificateAlreadyIssuedException() {
        super("Ya hay un certificado vigente de este título intermedio");
    }
}

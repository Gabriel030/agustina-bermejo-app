package com.red_escuela.backend.graduation.certificate.intermediatetitle.exception;

import com.red_escuela.backend.shared.exception.ConflictException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class IntermediateTitleCertificateRequestAlreadyOpenException extends ConflictException implements ReportsErrorCode {

    public IntermediateTitleCertificateRequestAlreadyOpenException() {
        super("Ya hay un pedido pendiente de certificado de este título intermedio");
    }
}

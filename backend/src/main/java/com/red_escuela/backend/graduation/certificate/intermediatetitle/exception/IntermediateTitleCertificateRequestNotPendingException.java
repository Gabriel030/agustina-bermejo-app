package com.red_escuela.backend.graduation.certificate.intermediatetitle.exception;

import com.red_escuela.backend.shared.exception.ConflictException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class IntermediateTitleCertificateRequestNotPendingException extends ConflictException implements ReportsErrorCode {

    public IntermediateTitleCertificateRequestNotPendingException() {
        super("El pedido ya fue resuelto");
    }
}

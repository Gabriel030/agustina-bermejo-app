package com.red_escuela.backend.graduation.certificate.intermediatetitle.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class IntermediateTitleCertificateRequestNotFoundException extends NotFoundException implements ReportsErrorCode {

    public IntermediateTitleCertificateRequestNotFoundException() {
        super("No existe el pedido de certificado de título intermedio");
    }
}

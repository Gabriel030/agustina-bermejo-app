package com.red_escuela.backend.graduation.certificate.intermediatetitle.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class IntermediateTitleCertificateNotFoundException extends NotFoundException implements ReportsErrorCode {

    public IntermediateTitleCertificateNotFoundException() {
        super("No existe el certificado de título intermedio");
    }
}

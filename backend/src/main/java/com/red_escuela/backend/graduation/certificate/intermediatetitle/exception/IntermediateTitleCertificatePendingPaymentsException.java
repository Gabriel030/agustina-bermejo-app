package com.red_escuela.backend.graduation.certificate.intermediatetitle.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class IntermediateTitleCertificatePendingPaymentsException extends UnprocessableEntityException implements ReportsErrorCode {

    public IntermediateTitleCertificatePendingPaymentsException() {
        super("Tenés pagos pendientes: regularizalos para pedir el certificado de título intermedio");
    }
}

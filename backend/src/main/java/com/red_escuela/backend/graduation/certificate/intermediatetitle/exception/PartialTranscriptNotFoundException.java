package com.red_escuela.backend.graduation.certificate.intermediatetitle.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class PartialTranscriptNotFoundException extends NotFoundException implements ReportsErrorCode {

    public PartialTranscriptNotFoundException() {
        super("No existe el analítico parcial del certificado de título intermedio");
    }
}

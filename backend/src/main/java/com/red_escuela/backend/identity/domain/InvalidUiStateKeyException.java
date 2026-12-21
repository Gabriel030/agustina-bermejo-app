package com.red_escuela.backend.identity.domain;

import com.red_escuela.backend.shared.exception.BadRequestException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class InvalidUiStateKeyException extends BadRequestException implements ReportsErrorCode {
    public InvalidUiStateKeyException() {
        super("La clave del estado de interfaz solo admite minúsculas, números, punto y guion (1 a 64 caracteres)");
    }
}

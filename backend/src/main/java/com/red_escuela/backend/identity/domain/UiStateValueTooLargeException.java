package com.red_escuela.backend.identity.domain;

import com.red_escuela.backend.shared.exception.PayloadTooLargeException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class UiStateValueTooLargeException extends PayloadTooLargeException implements ReportsErrorCode {
    public UiStateValueTooLargeException(int maxBytes) {
        super("El valor del estado de interfaz supera el máximo de " + maxBytes + " bytes");
    }
}

package com.red_escuela.backend.identity.domain;

import com.red_escuela.backend.shared.exception.NotFoundException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class UiStateNotFoundException extends NotFoundException implements ReportsErrorCode {
    public UiStateNotFoundException(String key) {
        super("Estado de interfaz no encontrado: " + key);
    }
}

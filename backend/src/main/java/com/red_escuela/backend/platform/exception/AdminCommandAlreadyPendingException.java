package com.red_escuela.backend.platform.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class AdminCommandAlreadyPendingException extends ConflictException {
    public AdminCommandAlreadyPendingException(String email) {
        super("Ya hay un pedido pendiente para " + email + " en este instituto");
    }
}

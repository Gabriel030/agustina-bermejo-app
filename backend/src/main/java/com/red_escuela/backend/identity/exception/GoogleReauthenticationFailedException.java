package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class GoogleReauthenticationFailedException extends BadRequestException {
    public GoogleReauthenticationFailedException() {
        super("No pudimos confirmar tu identidad con Google");
    }
}

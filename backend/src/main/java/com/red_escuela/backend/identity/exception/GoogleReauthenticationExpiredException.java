package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class GoogleReauthenticationExpiredException extends BadRequestException {
    public GoogleReauthenticationExpiredException() {
        super("La confirmación con Google venció");
    }
}

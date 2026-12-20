package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.UnauthorizedException;

public class TemporaryPasswordExpiredException extends UnauthorizedException {
    public TemporaryPasswordExpiredException() {
        super("La contraseña temporal venció");
    }
}

package com.red_escuela.backend.platform.exception;

import com.red_escuela.backend.shared.exception.UnauthorizedException;

public class InvalidInstituteCredentialException extends UnauthorizedException {
    public InvalidInstituteCredentialException() {
        super("La credencial del instituto falta, es inválida o fue revocada");
    }
}

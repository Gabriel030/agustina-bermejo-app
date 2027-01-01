package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class InvalidRoleCodeException extends BadRequestException {
    public InvalidRoleCodeException(String code) {
        super("El código de rol '" + code + "' no es válido: usá entre 3 y 30 letras mayúsculas, números o guiones bajos, empezando con una letra");
    }
}

package com.red_escuela.backend.shared.storage;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class InvalidImageException extends BadRequestException {
    public InvalidImageException() {
        super("La imagen no se puede leer o sus dimensiones están fuera de rango");
    }
}

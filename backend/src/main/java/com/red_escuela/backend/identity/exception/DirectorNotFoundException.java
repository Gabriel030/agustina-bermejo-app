package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class DirectorNotFoundException extends NotFoundException {
    public DirectorNotFoundException() {
        super("No existe un ADMIN con ese email en el instituto");
    }
}

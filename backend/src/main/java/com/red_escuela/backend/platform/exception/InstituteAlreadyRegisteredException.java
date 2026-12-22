package com.red_escuela.backend.platform.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class InstituteAlreadyRegisteredException extends ConflictException {
    public InstituteAlreadyRegisteredException(String name, String environment) {
        super("Ya hay un instituto registrado con el nombre " + name + " en el ambiente " + environment);
    }
}

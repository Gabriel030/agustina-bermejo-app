package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ClassroomNameTakenException extends ConflictException {
    public ClassroomNameTakenException(String name) {
        super("Ya existe un aula con el nombre " + name);
    }
}

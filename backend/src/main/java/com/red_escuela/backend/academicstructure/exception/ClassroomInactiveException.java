package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ClassroomInactiveException extends ConflictException {
    public ClassroomInactiveException(Long id) {
        super("El aula " + id + " está inactiva: reactivala para editarla");
    }
}

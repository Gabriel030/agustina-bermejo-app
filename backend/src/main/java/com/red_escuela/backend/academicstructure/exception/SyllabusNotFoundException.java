package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.shared.exception.NotFoundException;

public class SyllabusNotFoundException extends NotFoundException {
    public SyllabusNotFoundException(SyllabusOwnerReference owner) {
        super("No hay programa cargado para " + owner.describe());
    }
}

package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CycleHasSectionsException extends ConflictException {
    public CycleHasSectionsException(Long cycleId) {
        super("El ciclo " + cycleId + " ya tiene comisiones cargadas: no se puede cambiar el período ni eliminar");
    }
}

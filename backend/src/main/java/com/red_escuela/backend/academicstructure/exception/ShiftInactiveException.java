package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.academicstructure.domain.SectionShift;
import com.red_escuela.backend.shared.exception.ConflictException;

public class ShiftInactiveException extends ConflictException {
    public ShiftInactiveException(SectionShift shift) {
        super("El turno " + shift + " está apagado: no se pueden armar comisiones en esa franja");
    }
}

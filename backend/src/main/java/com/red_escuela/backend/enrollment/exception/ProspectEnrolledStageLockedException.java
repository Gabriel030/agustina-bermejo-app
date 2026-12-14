package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ProspectEnrolledStageLockedException extends ConflictException {
    public ProspectEnrolledStageLockedException(Long studentId) {
        super("El interesado " + studentId + " ya está inscripto y su etapa no se puede cambiar a mano");
    }
}

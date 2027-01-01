package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CourseRegistrationAlreadyClosedException extends ConflictException {

    public CourseRegistrationAlreadyClosedException() {
        super("La inscripción de esta comisión ya está cerrada. Para reabrirla, Dirección puede cambiar la fecha de cierre desde «Editar comisión»");
    }
}

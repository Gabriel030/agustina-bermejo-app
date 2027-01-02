package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ForbiddenException;

public class CourseSuspensionRequiresDirectionException extends ForbiddenException {

    public CourseSuspensionRequiresDirectionException() {
        super("Solo Dirección o Subdirección puede suspender una comisión. Pedíselo a Dirección");
    }
}

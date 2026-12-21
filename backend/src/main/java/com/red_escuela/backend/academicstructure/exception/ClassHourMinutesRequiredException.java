package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class ClassHourMinutesRequiredException extends UnprocessableEntityException {
    public ClassHourMinutesRequiredException() {
        super("Para llevar la asistencia por hora cátedra hay que indicar cuántos minutos dura una hora cátedra");
    }
}

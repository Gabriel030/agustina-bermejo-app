package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class ProspectTaskNotFoundException extends NotFoundException {
    public ProspectTaskNotFoundException(Long taskId) {
        super("No se encontró la tarea " + taskId);
    }
}

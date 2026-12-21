package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class CollectionTaskNotFoundException extends NotFoundException {

    public CollectionTaskNotFoundException(Long taskId) {
        super("No existe la tarea de cobranza " + taskId);
    }
}

package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ProspectFollowUpStaleException extends ConflictException {
    public ProspectFollowUpStaleException(Long studentId) {
        super("El seguimiento del interesado " + studentId + " cambió desde que se abrió");
    }
}

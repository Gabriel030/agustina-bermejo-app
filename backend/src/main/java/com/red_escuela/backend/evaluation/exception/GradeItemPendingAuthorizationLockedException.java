package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class GradeItemPendingAuthorizationLockedException extends ConflictException {
    public GradeItemPendingAuthorizationLockedException(String type, Integer sequenceNumber) {
        super("La nota " + type + " " + sequenceNumber + " está pendiente de autorización y no admite cambios");
    }
}

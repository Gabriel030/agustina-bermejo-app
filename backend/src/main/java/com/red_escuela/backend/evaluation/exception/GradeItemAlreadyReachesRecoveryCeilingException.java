package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class GradeItemAlreadyReachesRecoveryCeilingException extends ConflictException {
    public GradeItemAlreadyReachesRecoveryCeilingException(Long gradeItemId) {
        super("El parcial " + gradeItemId + " ya alcanza la nota necesaria y no se puede recuperar");
    }
}

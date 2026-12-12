package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class GradePublicationRequiresAuthorizationException extends ConflictException {
    public GradePublicationRequiresAuthorizationException(Long sectionId) {
        super("Las notas de la comisión " + sectionId + " pasan por autorización: hay que enviarlas a autorizar");
    }
}

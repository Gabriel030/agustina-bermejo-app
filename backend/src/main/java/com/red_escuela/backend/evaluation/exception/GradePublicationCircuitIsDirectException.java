package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class GradePublicationCircuitIsDirectException extends ConflictException {
    public GradePublicationCircuitIsDirectException(Long sectionId) {
        super("Las notas de la comisión " + sectionId + " se publican directo: no hay nada que enviar a autorizar");
    }
}

package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class GradeItemSubmissionNotPendingException extends ConflictException {
    public GradeItemSubmissionNotPendingException(Long sectionId, String type, Integer sequenceNumber) {
        super("La nota " + type + " " + sequenceNumber + " de la comisión " + sectionId + " no está pendiente de autorización");
    }
}

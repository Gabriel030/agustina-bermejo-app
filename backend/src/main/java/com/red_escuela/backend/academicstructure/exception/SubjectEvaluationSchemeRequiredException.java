package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class SubjectEvaluationSchemeRequiredException extends BadRequestException {
    public SubjectEvaluationSchemeRequiredException() {
        super("Una materia nueva necesita un esquema de evaluación");
    }
}

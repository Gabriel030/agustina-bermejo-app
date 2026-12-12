package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class SubjectEvaluationSchemeLockedException extends ConflictException {
    public SubjectEvaluationSchemeLockedException(Long subjectId) {
        super("No se puede cambiar el esquema de evaluación de la materia " + subjectId + " porque una de sus comisiones ya tiene notas cargadas");
    }
}

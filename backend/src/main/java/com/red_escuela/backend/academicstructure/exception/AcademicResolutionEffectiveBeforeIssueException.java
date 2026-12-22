package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

import java.time.LocalDate;

public class AcademicResolutionEffectiveBeforeIssueException extends BadRequestException {
    public AcademicResolutionEffectiveBeforeIssueException(LocalDate issuedOn, LocalDate effectiveFrom) {
        super("La vigencia no puede ser anterior a la fecha de emisión: emitida el " + issuedOn + ", vigente desde el "
                + effectiveFrom);
    }
}

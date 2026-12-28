package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PlanTransitionCandidateNotApplicableException extends ConflictException {

    public PlanTransitionCandidateNotApplicableException(Long candidateId) {
        super("El candidato " + candidateId + " no tiene decidido aplicar el pase");
    }
}

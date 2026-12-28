package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PlanTransitionCandidateNotApplicableException extends ConflictException {

    public PlanTransitionCandidateNotApplicableException(Long candidateId) {
        super("PLAN_TRANSITION_CANDIDATE_NOT_APPLICABLE", "El candidato " + candidateId + " no tiene decidido aplicar el pase");
    }
}

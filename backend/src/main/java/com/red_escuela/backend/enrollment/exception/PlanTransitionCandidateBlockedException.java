package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PlanTransitionCandidateBlockedException extends ConflictException {
    public PlanTransitionCandidateBlockedException(Long candidateId) {
        super("El candidato " + candidateId + " está bloqueado y no admite aplicar el pase");
    }
}

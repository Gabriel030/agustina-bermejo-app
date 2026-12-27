package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class PlanTransitionCandidateNotFoundException extends NotFoundException {
    public PlanTransitionCandidateNotFoundException(Long batchId, Long candidateId) {
        super("Candidato " + candidateId + " no encontrado en el lote de pase " + batchId);
    }
}

package com.red_escuela.backend.identity.usecase.preceptorcoverage;

import com.red_escuela.backend.identity.dto.ReassignPreceptorCoverageCommand;
import com.red_escuela.backend.identity.dto.ReassignPreceptorCoverageResponse;
import com.red_escuela.backend.identity.specialist.PreceptorCoverageReassigner;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReassignPreceptorCoverageService implements ReassignPreceptorCoverageUseCase {

    private final PreceptorCoverageReassigner preceptorCoverageReassigner;

    public ReassignPreceptorCoverageService(PreceptorCoverageReassigner preceptorCoverageReassigner) {
        this.preceptorCoverageReassigner = preceptorCoverageReassigner;
    }

    @Override
    public ReassignPreceptorCoverageResponse reassignPreceptorCoverage(ReassignPreceptorCoverageCommand command) {
        return preceptorCoverageReassigner.reassign(command);
    }
}

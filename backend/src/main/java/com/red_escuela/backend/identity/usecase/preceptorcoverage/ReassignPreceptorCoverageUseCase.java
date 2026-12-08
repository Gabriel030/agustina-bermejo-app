package com.red_escuela.backend.identity.usecase.preceptorcoverage;

import com.red_escuela.backend.identity.dto.ReassignPreceptorCoverageCommand;
import com.red_escuela.backend.identity.dto.ReassignPreceptorCoverageResponse;

public interface ReassignPreceptorCoverageUseCase {
    ReassignPreceptorCoverageResponse reassignPreceptorCoverage(ReassignPreceptorCoverageCommand command);
}

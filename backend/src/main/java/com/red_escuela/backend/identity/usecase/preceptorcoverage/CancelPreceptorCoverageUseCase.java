package com.red_escuela.backend.identity.usecase.preceptorcoverage;

import com.red_escuela.backend.identity.dto.PreceptorCoverageResult;

public interface CancelPreceptorCoverageUseCase {
    PreceptorCoverageResult cancelPreceptorCoverage(Long coverageId, Long actorId);
}

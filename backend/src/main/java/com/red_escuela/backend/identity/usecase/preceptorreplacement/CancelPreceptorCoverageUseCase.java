package com.red_escuela.backend.identity.usecase.preceptorreplacement;

import com.red_escuela.backend.identity.dto.PreceptorCoverageResult;

public interface CancelPreceptorCoverageUseCase {
    PreceptorCoverageResult cancelPreceptorCoverage(Long coverageId, Long actorId);
}

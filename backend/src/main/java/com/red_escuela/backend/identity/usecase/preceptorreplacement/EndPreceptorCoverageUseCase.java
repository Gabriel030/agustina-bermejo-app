package com.red_escuela.backend.identity.usecase.preceptorreplacement;

import com.red_escuela.backend.identity.dto.PreceptorCoverageResult;

public interface EndPreceptorCoverageUseCase {
    PreceptorCoverageResult endPreceptorCoverage(Long coverageId, Long actorId);
}

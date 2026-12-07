package com.red_escuela.backend.identity.usecase.preceptorcoverage;

import com.red_escuela.backend.identity.dto.CreatePreceptorCoverageCommand;
import com.red_escuela.backend.identity.dto.PreceptorCoverageResult;

public interface CreatePreceptorCoverageUseCase {
    PreceptorCoverageResult createPreceptorCoverage(CreatePreceptorCoverageCommand command);
}

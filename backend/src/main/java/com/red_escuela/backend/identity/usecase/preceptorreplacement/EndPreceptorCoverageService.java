package com.red_escuela.backend.identity.usecase.preceptorreplacement;

import com.red_escuela.backend.identity.dto.PreceptorCoverageResult;
import com.red_escuela.backend.identity.service.ClosePreceptorCoverageTransaction;
import com.red_escuela.backend.identity.specialist.PreceptorCoverageReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class EndPreceptorCoverageService implements EndPreceptorCoverageUseCase {
    private final ClosePreceptorCoverageTransaction closePreceptorCoverageTransaction;
    private final PreceptorCoverageReader preceptorCoverageReader;

    public EndPreceptorCoverageService(ClosePreceptorCoverageTransaction closePreceptorCoverageTransaction,
                                       PreceptorCoverageReader preceptorCoverageReader) {
        this.closePreceptorCoverageTransaction = closePreceptorCoverageTransaction;
        this.preceptorCoverageReader = preceptorCoverageReader;
    }

    @Override
    public PreceptorCoverageResult endPreceptorCoverage(Long coverageId, Long actorId) {
        closePreceptorCoverageTransaction.endCurrentCoverage(coverageId, actorId);
        return preceptorCoverageReader.read(coverageId);
    }
}

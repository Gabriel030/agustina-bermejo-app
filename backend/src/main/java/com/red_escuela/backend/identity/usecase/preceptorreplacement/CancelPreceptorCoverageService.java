package com.red_escuela.backend.identity.usecase.preceptorreplacement;

import com.red_escuela.backend.identity.dto.PreceptorCoverageResult;
import com.red_escuela.backend.identity.service.ClosePreceptorCoverageTransaction;
import com.red_escuela.backend.identity.specialist.PreceptorCoverageReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CancelPreceptorCoverageService implements CancelPreceptorCoverageUseCase {
    private final ClosePreceptorCoverageTransaction closePreceptorCoverageTransaction;
    private final PreceptorCoverageReader preceptorCoverageReader;

    public CancelPreceptorCoverageService(ClosePreceptorCoverageTransaction closePreceptorCoverageTransaction,
                                          PreceptorCoverageReader preceptorCoverageReader) {
        this.closePreceptorCoverageTransaction = closePreceptorCoverageTransaction;
        this.preceptorCoverageReader = preceptorCoverageReader;
    }

    @Override
    public PreceptorCoverageResult cancelPreceptorCoverage(Long coverageId, Long actorId) {
        closePreceptorCoverageTransaction.cancelUpcomingCoverage(coverageId, actorId);
        return preceptorCoverageReader.read(coverageId);
    }
}

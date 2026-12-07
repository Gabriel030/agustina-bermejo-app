package com.red_escuela.backend.identity.usecase.preceptorreplacement;

import com.red_escuela.backend.identity.dto.CreatePreceptorCoverageCommand;
import com.red_escuela.backend.identity.dto.PreceptorCoverageResult;
import com.red_escuela.backend.identity.service.CreatePreceptorCoverageTransaction;
import com.red_escuela.backend.identity.specialist.PreceptorCoverageReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreatePreceptorCoverageService implements CreatePreceptorCoverageUseCase {
    private final CreatePreceptorCoverageTransaction createPreceptorCoverageTransaction;
    private final PreceptorCoverageReader preceptorCoverageReader;

    public CreatePreceptorCoverageService(CreatePreceptorCoverageTransaction createPreceptorCoverageTransaction,
                                          PreceptorCoverageReader preceptorCoverageReader) {
        this.createPreceptorCoverageTransaction = createPreceptorCoverageTransaction;
        this.preceptorCoverageReader = preceptorCoverageReader;
    }

    @Override
    public PreceptorCoverageResult createPreceptorCoverage(CreatePreceptorCoverageCommand command) {
        return preceptorCoverageReader.read(createPreceptorCoverageTransaction.create(command));
    }
}

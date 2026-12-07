package com.red_escuela.backend.identity.usecase.preceptorreplacement;

import com.red_escuela.backend.identity.dto.ListPreceptorCoveragesCommand;
import com.red_escuela.backend.identity.dto.PreceptorCoverageResult;
import com.red_escuela.backend.identity.specialist.PreceptorCoverageReader;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListPreceptorCoveragesService implements ListPreceptorCoveragesUseCase {
    private final PreceptorCoverageReader preceptorCoverageReader;

    public ListPreceptorCoveragesService(PreceptorCoverageReader preceptorCoverageReader) {
        this.preceptorCoverageReader = preceptorCoverageReader;
    }

    @Override
    public List<PreceptorCoverageResult> listPreceptorCoverages(ListPreceptorCoveragesCommand command) {
        return preceptorCoverageReader.list(command);
    }
}

package com.red_escuela.backend.identity.usecase.preceptorreplacement;

import com.red_escuela.backend.identity.dto.ListPreceptorCoveragesCommand;
import com.red_escuela.backend.identity.dto.PreceptorCoverageResult;

import java.util.List;

public interface ListPreceptorCoveragesUseCase {
    List<PreceptorCoverageResult> listPreceptorCoverages(ListPreceptorCoveragesCommand command);
}

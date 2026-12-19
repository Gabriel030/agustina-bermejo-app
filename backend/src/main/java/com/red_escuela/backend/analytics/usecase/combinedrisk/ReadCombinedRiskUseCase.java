package com.red_escuela.backend.analytics.usecase.combinedrisk;

import com.red_escuela.backend.analytics.dto.CombinedRiskResponse;

public interface ReadCombinedRiskUseCase {
    CombinedRiskResponse read(ReadCombinedRiskCommand command);
}

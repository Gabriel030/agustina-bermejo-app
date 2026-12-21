package com.red_escuela.backend.analytics.usecase.combinedrisk;

import com.red_escuela.backend.analytics.dto.CombinedRiskResponse;
import com.red_escuela.backend.analytics.specialist.CombinedRiskLister;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReadCombinedRiskService implements ReadCombinedRiskUseCase {

    private final CombinedRiskLister combinedRiskLister;

    public ReadCombinedRiskService(CombinedRiskLister combinedRiskLister) {
        this.combinedRiskLister = combinedRiskLister;
    }

    @Override
    public CombinedRiskResponse read(ReadCombinedRiskCommand command) {
        return combinedRiskLister.list(command.programId(), command.termId(), command.page(), command.size());
    }
}

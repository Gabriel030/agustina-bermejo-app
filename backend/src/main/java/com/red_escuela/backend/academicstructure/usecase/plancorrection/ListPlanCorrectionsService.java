package com.red_escuela.backend.academicstructure.usecase.plancorrection;

import com.red_escuela.backend.academicstructure.dto.PlanCorrectionHistoryEntryResponse;
import com.red_escuela.backend.academicstructure.service.PlanCorrectionHistoryReader;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListPlanCorrectionsService implements ListPlanCorrectionsUseCase {

    private final PlanCorrectionHistoryReader historyReader;

    public ListPlanCorrectionsService(PlanCorrectionHistoryReader historyReader) {
        this.historyReader = historyReader;
    }

    @Override
    public List<PlanCorrectionHistoryEntryResponse> listPlanCorrections(Long planId) {
        return historyReader.listByPlan(planId);
    }
}

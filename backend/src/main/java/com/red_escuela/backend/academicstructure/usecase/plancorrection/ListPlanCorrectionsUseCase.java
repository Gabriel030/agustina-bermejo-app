package com.red_escuela.backend.academicstructure.usecase.plancorrection;

import com.red_escuela.backend.academicstructure.dto.PlanCorrectionHistoryEntryResponse;

import java.util.List;

public interface ListPlanCorrectionsUseCase {
    List<PlanCorrectionHistoryEntryResponse> listPlanCorrections(Long planId);
}

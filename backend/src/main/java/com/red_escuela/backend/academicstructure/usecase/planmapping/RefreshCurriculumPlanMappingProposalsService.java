package com.red_escuela.backend.academicstructure.usecase.planmapping;

import com.red_escuela.backend.academicstructure.dto.CurriculumPlanMappingResponse;
import com.red_escuela.backend.academicstructure.service.PlanMappingDrafter;
import com.red_escuela.backend.academicstructure.service.PlanMappingReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RefreshCurriculumPlanMappingProposalsService implements RefreshCurriculumPlanMappingProposalsUseCase {

    private final PlanMappingDrafter drafter;
    private final PlanMappingReader reader;

    public RefreshCurriculumPlanMappingProposalsService(PlanMappingDrafter drafter, PlanMappingReader reader) {
        this.drafter = drafter;
        this.reader = reader;
    }

    @Override
    public CurriculumPlanMappingResponse refreshCurriculumPlanMappingProposals(Long mappingId) {
        drafter.refreshProposals(mappingId);
        return reader.get(mappingId);
    }
}

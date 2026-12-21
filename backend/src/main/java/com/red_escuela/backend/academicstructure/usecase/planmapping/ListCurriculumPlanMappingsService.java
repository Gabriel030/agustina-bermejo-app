package com.red_escuela.backend.academicstructure.usecase.planmapping;

import com.red_escuela.backend.academicstructure.dto.CurriculumPlanMappingSummaryResponse;
import java.util.List;
import com.red_escuela.backend.academicstructure.service.PlanMappingReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListCurriculumPlanMappingsService implements ListCurriculumPlanMappingsUseCase {

    private final PlanMappingReader reader;

    public ListCurriculumPlanMappingsService(PlanMappingReader reader) {
        this.reader = reader;
    }

    @Override
    public List<CurriculumPlanMappingSummaryResponse> listCurriculumPlanMappings(Long toPlanId) {
        return reader.listTowards(toPlanId);
    }
}

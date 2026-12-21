package com.red_escuela.backend.academicstructure.usecase.planmapping;

import com.red_escuela.backend.academicstructure.dto.CurriculumPlanMappingResponse;
import com.red_escuela.backend.academicstructure.service.PlanMappingReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetCurriculumPlanMappingService implements GetCurriculumPlanMappingUseCase {

    private final PlanMappingReader reader;

    public GetCurriculumPlanMappingService(PlanMappingReader reader) {
        this.reader = reader;
    }

    @Override
    public CurriculumPlanMappingResponse getCurriculumPlanMapping(Long mappingId) {
        return reader.get(mappingId);
    }
}

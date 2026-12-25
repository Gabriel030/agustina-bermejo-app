package com.red_escuela.backend.academicstructure.usecase.planmapping;

import com.red_escuela.backend.academicstructure.dto.CurriculumPlanMappingResponse;
import com.red_escuela.backend.academicstructure.service.PlanMappingReader;
import com.red_escuela.backend.academicstructure.service.PlanMappingSubmitter;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class SubmitCurriculumPlanMappingService implements SubmitCurriculumPlanMappingUseCase {

    private final PlanMappingSubmitter submitter;
    private final PlanMappingReader reader;

    public SubmitCurriculumPlanMappingService(PlanMappingSubmitter submitter, PlanMappingReader reader) {
        this.submitter = submitter;
        this.reader = reader;
    }

    @Override
    public CurriculumPlanMappingResponse submitCurriculumPlanMapping(Long mappingId) {
        submitter.submit(mappingId);
        return reader.get(mappingId);
    }
}

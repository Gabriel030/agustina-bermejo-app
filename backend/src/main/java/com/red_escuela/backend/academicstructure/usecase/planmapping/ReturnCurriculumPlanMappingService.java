package com.red_escuela.backend.academicstructure.usecase.planmapping;

import com.red_escuela.backend.academicstructure.dto.CurriculumPlanMappingResponse;
import com.red_escuela.backend.academicstructure.service.PlanMappingReader;
import com.red_escuela.backend.academicstructure.service.PlanMappingSubmitter;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReturnCurriculumPlanMappingService implements ReturnCurriculumPlanMappingUseCase {

    private final PlanMappingSubmitter submitter;
    private final PlanMappingReader reader;

    public ReturnCurriculumPlanMappingService(PlanMappingSubmitter submitter, PlanMappingReader reader) {
        this.submitter = submitter;
        this.reader = reader;
    }

    @Override
    public CurriculumPlanMappingResponse returnCurriculumPlanMapping(ReturnCurriculumPlanMappingCommand command) {
        submitter.returnToDraft(command.mappingId(), command.notes());
        return reader.get(command.mappingId());
    }
}

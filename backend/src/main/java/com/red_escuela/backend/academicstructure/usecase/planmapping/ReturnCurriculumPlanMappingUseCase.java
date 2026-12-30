package com.red_escuela.backend.academicstructure.usecase.planmapping;

import com.red_escuela.backend.academicstructure.dto.CurriculumPlanMappingResponse;

public interface ReturnCurriculumPlanMappingUseCase {
    CurriculumPlanMappingResponse returnCurriculumPlanMapping(ReturnCurriculumPlanMappingCommand command);
}

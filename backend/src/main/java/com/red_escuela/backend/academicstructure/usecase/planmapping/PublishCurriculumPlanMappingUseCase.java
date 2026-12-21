package com.red_escuela.backend.academicstructure.usecase.planmapping;

import com.red_escuela.backend.academicstructure.dto.CurriculumPlanMappingResponse;
public interface PublishCurriculumPlanMappingUseCase {
    CurriculumPlanMappingResponse publishCurriculumPlanMapping(Long mappingId);
}

package com.red_escuela.backend.academicstructure.usecase.planmapping;

import com.red_escuela.backend.academicstructure.dto.CurriculumPlanMappingSummaryResponse;
import java.util.List;
public interface ListCurriculumPlanMappingsUseCase {
    List<CurriculumPlanMappingSummaryResponse> listCurriculumPlanMappings(Long toPlanId);
}

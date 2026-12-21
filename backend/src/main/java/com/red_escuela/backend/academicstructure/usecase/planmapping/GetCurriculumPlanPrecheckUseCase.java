package com.red_escuela.backend.academicstructure.usecase.planmapping;

import com.red_escuela.backend.academicstructure.dto.CurriculumPlanPrecheckResponse;
public interface GetCurriculumPlanPrecheckUseCase {
    CurriculumPlanPrecheckResponse getCurriculumPlanPrecheck(Long planId);
}

package com.red_escuela.backend.academicstructure.usecase.planmapping;

import com.red_escuela.backend.academicstructure.dto.CurriculumPlanPrecheckResponse;
import com.red_escuela.backend.academicstructure.service.CurriculumPlanPrecheckReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetCurriculumPlanPrecheckService implements GetCurriculumPlanPrecheckUseCase {

    private final CurriculumPlanPrecheckReader reader;

    public GetCurriculumPlanPrecheckService(CurriculumPlanPrecheckReader reader) {
        this.reader = reader;
    }

    @Override
    public CurriculumPlanPrecheckResponse getCurriculumPlanPrecheck(Long planId) {
        return reader.precheck(planId);
    }
}

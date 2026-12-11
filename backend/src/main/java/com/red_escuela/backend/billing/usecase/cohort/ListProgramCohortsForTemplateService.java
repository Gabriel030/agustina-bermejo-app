package com.red_escuela.backend.billing.usecase.cohort;

import com.red_escuela.backend.billing.dto.ProgramCohortResponse;
import com.red_escuela.backend.billing.cohort.service.ProgramCohortLister;
import com.red_escuela.backend.billing.cohort.service.ProgramCohortCreatorNameResolver;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListProgramCohortsForTemplateService implements ListProgramCohortsForTemplateUseCase {

    private final ProgramCohortLister programCohortLister;
    private final ProgramCohortCreatorNameResolver creatorNameResolver;

    public ListProgramCohortsForTemplateService(ProgramCohortLister programCohortLister, ProgramCohortCreatorNameResolver creatorNameResolver) {
        this.programCohortLister = programCohortLister;
        this.creatorNameResolver = creatorNameResolver;
    }

    @Override
    public List<ProgramCohortResponse.CohortWithCreator> list(Long templateId) {
        return creatorNameResolver.attachCreatorNames(programCohortLister.listForTemplate(templateId));
    }
}

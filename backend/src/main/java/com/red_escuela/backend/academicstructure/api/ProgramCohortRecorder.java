package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.repository.ProgramCohortRepository;
import com.red_escuela.backend.academicstructure.service.ProgramCohortCodeGenerator;
import org.springframework.stereotype.Service;

@Service
public class ProgramCohortRecorder {

    private final ProgramCohortRepository programCohortRepository;
    private final CurrentCurriculumPlanProvider currentCurriculumPlanProvider;
    private final ProgramCohortCodeGenerator codeGenerator;

    public ProgramCohortRecorder(ProgramCohortRepository programCohortRepository,
                                 CurrentCurriculumPlanProvider currentCurriculumPlanProvider,
                                 ProgramCohortCodeGenerator codeGenerator) {
        this.programCohortRepository = programCohortRepository;
        this.currentCurriculumPlanProvider = currentCurriculumPlanProvider;
        this.codeGenerator = codeGenerator;
    }

    public ProgramCohort save(ProgramCohort cohort) {
        if (cohort.getPlan() == null) {
            cohort.setPlan(currentCurriculumPlanProvider.currentPlanOfProgramId(cohort.getProgramId()));
        }
        if (cohort.getCode() == null) {
            cohort.setCode(codeGenerator.generate(cohort.getProgramId(), cohort.getTermId(), cohort.getIntake(), cohort.getCursadaStart()));
        }
        return programCohortRepository.save(cohort);
    }
}

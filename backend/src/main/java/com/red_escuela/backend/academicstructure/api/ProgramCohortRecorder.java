package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.repository.ProgramCohortRepository;
import com.red_escuela.backend.identity.entity.Person;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProgramCohortRecorder {

    private final ProgramCohortRepository programCohortRepository;
    private final CurrentCurriculumPlanProvider currentCurriculumPlanProvider;
    private final ProgramCohortCodeGenerator codeGenerator;

    private final EntityManager entityManager;

    public ProgramCohortRecorder(ProgramCohortRepository programCohortRepository,
                                 CurrentCurriculumPlanProvider currentCurriculumPlanProvider,
                                 ProgramCohortCodeGenerator codeGenerator, EntityManager entityManager) {
        this.entityManager = entityManager;
        this.programCohortRepository = programCohortRepository;
        this.currentCurriculumPlanProvider = currentCurriculumPlanProvider;
        this.codeGenerator = codeGenerator;
    }

    @Transactional
    public ProgramCohortView openCohort(NewProgramCohort command) {
        ProgramCohort cohort = new ProgramCohort();
        cohort.setTemplateId(command.templateId());
        cohort.setProgramId(command.programId());
        cohort.setTermId(command.termId());
        cohort.setIntake(command.intake());
        cohort.setAdmissionStart(command.admissionStart());
        cohort.setAdmissionEnd(command.admissionEnd());
        cohort.setCursadaStart(command.cursadaStart());
        cohort.setCreatedBy(entityManager.getReference(Person.class, command.createdByPersonId()));
        return ProgramCohortView.of(save(cohort));
    }

    public ProgramCohort save(ProgramCohort cohort) {
        if (cohort.getPlan() == null) {
            cohort.setPlan(currentCurriculumPlanProvider.planInForceOn(cohort.getProgramId(), cohort.getCursadaStart()));
        }
        if (cohort.getCode() == null) {
            cohort.setCode(codeGenerator.generate(cohort.getProgramId(), cohort.getTermId(), cohort.getIntake(), cohort.getCursadaStart()));
        }
        cohort.scheduleExpectedGraduation();
        return programCohortRepository.save(cohort);
    }
}

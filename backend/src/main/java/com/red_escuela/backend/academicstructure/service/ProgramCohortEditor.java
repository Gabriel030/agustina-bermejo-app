package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.CurriculumPlanEnrollmentActivityPort;
import com.red_escuela.backend.academicstructure.api.ProgramCohortNotFoundException;
import com.red_escuela.backend.academicstructure.dto.UpdateProgramCohortRequest;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.exception.ProgramCohortHasEnrollmentsException;
import com.red_escuela.backend.academicstructure.repository.ProgramCohortRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProgramCohortEditor {

    private final ProgramCohortRepository cohortRepository;
    private final CurriculumPlanEnrollmentActivityPort enrollmentActivityPort;

    public ProgramCohortEditor(ProgramCohortRepository cohortRepository,
                               CurriculumPlanEnrollmentActivityPort enrollmentActivityPort) {
        this.cohortRepository = cohortRepository;
        this.enrollmentActivityPort = enrollmentActivityPort;
    }

    @Transactional
    public ProgramCohort changeDates(Long cohortId, UpdateProgramCohortRequest request) {
        ProgramCohort cohort = cohortRepository.findById(cohortId)
                .orElseThrow(() -> new ProgramCohortNotFoundException(cohortId));
        if (enrollmentActivityPort.hasEnrollmentsInCohort(cohortId)) {
            throw new ProgramCohortHasEnrollmentsException(cohortId);
        }
        cohort.setAdmissionStart(request.admissionStart());
        cohort.setAdmissionEnd(request.admissionEnd());
        cohort.setCursadaStart(request.cursadaStart());
        cohort.scheduleExpectedGraduation();
        return cohortRepository.save(cohort);
    }
}

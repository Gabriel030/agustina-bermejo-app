package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.ProgramCohortNotFoundException;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.repository.ProgramCohortRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class ProgramCohortActivation {

    private final ProgramCohortRepository cohortRepository;
    private final Clock clock;

    public ProgramCohortActivation(ProgramCohortRepository cohortRepository, Clock clock) {
        this.cohortRepository = cohortRepository;
        this.clock = clock;
    }

    @Transactional
    public ProgramCohort deactivate(Long cohortId) {
        ProgramCohort cohort = find(cohortId);
        if (!cohort.isDeactivated()) {
            cohort.markDeactivated(LocalDateTime.now(clock));
        }
        return cohortRepository.save(cohort);
    }

    @Transactional
    public ProgramCohort reactivate(Long cohortId) {
        ProgramCohort cohort = find(cohortId);
        cohort.markReactivated();
        return cohortRepository.save(cohort);
    }

    private ProgramCohort find(Long cohortId) {
        return cohortRepository.findById(cohortId).orElseThrow(() -> new ProgramCohortNotFoundException(cohortId));
    }
}

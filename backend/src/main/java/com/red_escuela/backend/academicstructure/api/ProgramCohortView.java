package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ProgramCohortView(Long id, String code, Long programId, Long termId, Long templateId, Long planId, String planName, CohortIntake intake,
                                LocalDate admissionStart, LocalDate admissionEnd, LocalDate cursadaStart, LocalDateTime createdAt,
                                LocalDateTime openedAt, Long createdByPersonId, LocalDateTime deactivatedAt) {

    static ProgramCohortView of(ProgramCohort cohort) {
        return new ProgramCohortView(cohort.getId(), cohort.getCode(), cohort.getProgramId(), cohort.getTermId(), cohort.getTemplateId(),
                cohort.getPlan().getId(), cohort.getPlan().getName(), cohort.getIntake(), cohort.getAdmissionStart(),
                cohort.getAdmissionEnd(), cohort.getCursadaStart(), cohort.getCreatedAt(), cohort.getOpenedAt(),
                cohort.getCreatedBy().getId(), cohort.getDeactivatedAt());
    }

    public boolean isAdmissionOpenOn(LocalDate day) {
        return openedAt != null && deactivatedAt == null && !day.isBefore(admissionStart) && !day.isAfter(admissionEnd);
    }
}

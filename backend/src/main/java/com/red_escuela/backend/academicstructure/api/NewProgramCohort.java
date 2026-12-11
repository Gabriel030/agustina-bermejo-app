package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;

import java.time.LocalDate;

public record NewProgramCohort(Long templateId, Long programId, Long termId, CohortIntake intake, LocalDate admissionStart,
                               LocalDate admissionEnd, LocalDate cursadaStart, Long createdByPersonId) {
}

package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.ProgramDuration;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

record PublicCohortSchedule(Boolean admissionOpen, List<PublicStartDate> startDates) {

    static PublicCohortSchedule of(List<ProgramCohort> cohorts, Integer durationMonths, LocalDate today) {
        List<ProgramCohort> offered = cohorts.stream()
                .filter(cohort -> cohort.isOpen() && !cohort.isDeactivated())
                .toList();
        Boolean admissionOpen = offered.isEmpty() ? null
                : offered.stream().anyMatch(cohort -> cohort.isAdmissionOpenOn(today));
        List<PublicStartDate> startDates = offered.stream()
                .map(ProgramCohort::getCursadaStart)
                .filter(Objects::nonNull)
                .filter(start -> !start.isBefore(today))
                .distinct()
                .sorted()
                .map(start -> new PublicStartDate(start,
                        ProgramDuration.expectedGraduationOn(start, durationMonths).orElse(null), null))
                .toList();
        return new PublicCohortSchedule(admissionOpen, startDates);
    }
}

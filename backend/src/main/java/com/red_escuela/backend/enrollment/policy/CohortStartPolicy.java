package com.red_escuela.backend.enrollment.policy;

import java.time.LocalDate;
import java.time.Month;
import java.util.Optional;

public class CohortStartPolicy {

    public Optional<LocalDate> cohortStartOf(LocalDate cohortCursadaStart, Integer entryYear) {
        if (cohortCursadaStart != null) {
            return Optional.of(cohortCursadaStart);
        }
        if (entryYear != null) {
            return Optional.of(LocalDate.of(entryYear, Month.MARCH, 1));
        }
        return Optional.empty();
    }
}

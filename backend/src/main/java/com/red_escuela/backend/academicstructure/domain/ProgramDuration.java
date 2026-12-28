package com.red_escuela.backend.academicstructure.domain;

import java.time.LocalDate;
import java.util.Optional;

public final class ProgramDuration {

    private static final int MONTHS_PER_YEAR = 12;

    private ProgramDuration() {
    }

    public static Integer monthsFor(Integer totalYears, Integer currentMonths) {
        if (totalYears == null) {
            return currentMonths;
        }
        if (currentMonths != null && yearsSpannedBy(currentMonths) == totalYears) {
            return currentMonths;
        }
        return totalYears * MONTHS_PER_YEAR;
    }

    public static Optional<LocalDate> expectedGraduationOn(LocalDate cursadaStart, Integer totalMonths) {
        if (cursadaStart == null || totalMonths == null) {
            return Optional.empty();
        }
        return Optional.of(cursadaStart.plusMonths(totalMonths).minusDays(1));
    }

    private static int yearsSpannedBy(int months) {
        return (months + MONTHS_PER_YEAR - 1) / MONTHS_PER_YEAR;
    }
}

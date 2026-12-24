package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.academicstructure.api.CurriculumPlanFinder;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class ExpectedGraduationDateResolver {

    private static final int MONTHS_PER_YEAR = 12;

    private final CurriculumPlanFinder curriculumPlanFinder;

    public ExpectedGraduationDateResolver(CurriculumPlanFinder curriculumPlanFinder) {
        this.curriculumPlanFinder = curriculumPlanFinder;
    }

    public Optional<LocalDate> resolve(LocalDate cohortStart, Long planId) {
        Integer totalYears = curriculumPlanFinder.findOrThrow(planId).totalYears();
        if (cohortStart == null || totalYears == null) {
            return Optional.empty();
        }
        LocalDate expectedGraduationOn = cohortStart.plusMonths((long) totalYears * MONTHS_PER_YEAR).minusDays(1);
        return Optional.of(expectedGraduationOn);
    }
}

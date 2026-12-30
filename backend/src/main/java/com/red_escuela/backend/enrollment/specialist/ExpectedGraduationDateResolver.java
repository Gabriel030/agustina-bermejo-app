package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.academicstructure.api.CurriculumPlanFinder;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class ExpectedGraduationDateResolver {

    private final CurriculumPlanFinder curriculumPlanFinder;

    public ExpectedGraduationDateResolver(CurriculumPlanFinder curriculumPlanFinder) {
        this.curriculumPlanFinder = curriculumPlanFinder;
    }

    public Optional<LocalDate> resolve(LocalDate recorded, LocalDate cohortStart, Long planId) {
        return Optional.ofNullable(recorded)
                .or(() -> curriculumPlanFinder.expectedGraduationOn(planId, cohortStart));
    }
}

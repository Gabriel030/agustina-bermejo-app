package com.red_escuela.backend.graduation.specialist;

import com.red_escuela.backend.academicstructure.api.SectionClosureGuard;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.enrollment.api.ProgramProgressReader;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import org.springframework.stereotype.Service;

@Service
public class GraduationEligibilityChecker {

    private final ProgramProgressReader programProgressReader;
    private final SectionEnrollmentFinder sectionEnrollmentFinder;
    private final SectionClosureGuard sectionClosureGuard;

    public GraduationEligibilityChecker(ProgramProgressReader programProgressReader,
                                        SectionEnrollmentFinder sectionEnrollmentFinder,
                                        SectionClosureGuard sectionClosureGuard) {
        this.programProgressReader = programProgressReader;
        this.sectionEnrollmentFinder = sectionEnrollmentFinder;
        this.sectionClosureGuard = sectionClosureGuard;
    }

    public boolean isEligibleToGraduate(Long programEnrollmentId) {
        return programProgressReader.calculateProgress(programEnrollmentId).eligibleToComplete()
                && allPromotionsHaveClosedActa(programEnrollmentId);
    }

    private boolean allPromotionsHaveClosedActa(Long programEnrollmentId) {
        return sectionEnrollmentFinder.findPromotedSectionIds(programEnrollmentId).stream()
                .allMatch(sectionId -> sectionClosureGuard.isClosed(SectionKind.PROGRAM, sectionId));
    }
}

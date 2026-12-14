package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.exception.IntermediateTitleNotInPlanException;
import com.red_escuela.backend.enrollment.api.IntermediateTitleEligibilityFinder;
import com.red_escuela.backend.enrollment.api.IntermediateTitleEligibilityView.TitleEligibility;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class IntermediateTitleEligibilityResolver {

    private final IntermediateTitleEligibilityFinder eligibilityFinder;

    public IntermediateTitleEligibilityResolver(IntermediateTitleEligibilityFinder eligibilityFinder) {
        this.eligibilityFinder = eligibilityFinder;
    }

    @Transactional(readOnly = true)
    public TitleEligibility eligibilityOf(Long programEnrollmentId, Long titleId) {
        return eligibilityFinder.read(programEnrollmentId).titles().stream()
                .filter(title -> title.titleId().equals(titleId))
                .findFirst()
                .orElseThrow(IntermediateTitleNotInPlanException::new);
    }
}

package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.api.IntermediateTitleEligibilityFinder;
import com.red_escuela.backend.enrollment.api.IntermediateTitleEligibilityView;
import org.springframework.stereotype.Component;

@Component
public class IntermediateTitleEligibilityReader {

    private final IntermediateTitleEligibilityFinder finder;

    public IntermediateTitleEligibilityReader(IntermediateTitleEligibilityFinder finder) {
        this.finder = finder;
    }

    public IntermediateTitleEligibilityView read(Long programEnrollmentId) {
        return finder.read(programEnrollmentId);
    }

    public IntermediateTitleEligibilityView readOwn(Long studentId, Long programEnrollmentId) {
        return finder.readOwn(studentId, programEnrollmentId);
    }
}

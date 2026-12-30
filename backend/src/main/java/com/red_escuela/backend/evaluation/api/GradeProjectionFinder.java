package com.red_escuela.backend.evaluation.api;

import com.red_escuela.backend.evaluation.specialist.GradeProjectionCalculator;
import org.springframework.stereotype.Component;

@Component
public class GradeProjectionFinder {

    private final GradeProjectionCalculator calculator;

    public GradeProjectionFinder(GradeProjectionCalculator calculator) {
        this.calculator = calculator;
    }

    public GradeProjectionView findOfProgramEnrollment(Long enrollmentId) {
        return calculator.calculateProgramEnrollment(enrollmentId);
    }
}

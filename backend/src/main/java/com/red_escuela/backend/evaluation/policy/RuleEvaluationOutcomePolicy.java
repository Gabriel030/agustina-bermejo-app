package com.red_escuela.backend.evaluation.policy;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.FinalGradeType;
import com.red_escuela.backend.evaluation.domain.CourseworkOutcome;
import com.red_escuela.backend.evaluation.rules.RuleEvaluation;

import java.util.Optional;

public final class RuleEvaluationOutcomePolicy {

    public Optional<CourseworkOutcome> courseworkOutcomeOf(RuleEvaluation evaluation) {
        if (evaluation.isPending()) {
            return Optional.empty();
        }
        return switch (evaluation.outcome()) {
            case FAILED -> Optional.of(new CourseworkOutcome(EnrollmentStatus.FAILED, null, null));
            case GOES_TO_FINAL -> Optional.of(new CourseworkOutcome(EnrollmentStatus.REGULAR, null, null));
            case PROMOTES -> Optional.of(new CourseworkOutcome(
                    EnrollmentStatus.APPROVED, evaluation.finalGrade().orElseThrow(), FinalGradeType.PROMOTION));
            case IN_PROGRESS, REGULAR, REGULAR_NO_PROMOTION, REINCORPORATES, RETAKES, FREE -> Optional.empty();
        };
    }
}

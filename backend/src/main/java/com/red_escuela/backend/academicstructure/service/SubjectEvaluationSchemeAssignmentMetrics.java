package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.SubjectEvaluationAssignmentBlockReason;
import com.red_escuela.backend.academicstructure.dto.SubjectEvaluationAssignmentItem;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class SubjectEvaluationSchemeAssignmentMetrics {

    private enum Outcome {
        ASSIGNED,
        SUBJECT_NOT_FOUND,
        SUBJECT_UNDER_REVIEW,
        SCHEME_ALREADY_ASSIGNED,
        SECTIONS_CLOSED,
        INCOMPATIBLE_GRADES;

        static Outcome of(SubjectEvaluationAssignmentItem item) {
            SubjectEvaluationAssignmentBlockReason reason = item.reason();
            return reason == null ? ASSIGNED : valueOf(reason.name());
        }
    }

    private final MeterRegistry meterRegistry;

    public SubjectEvaluationSchemeAssignmentMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void countOutcome(SubjectEvaluationAssignmentItem item) {
        meterRegistry.counter("subject_evaluation_scheme_assignment_total", "outcome", Outcome.of(item).name()).increment();
    }
}

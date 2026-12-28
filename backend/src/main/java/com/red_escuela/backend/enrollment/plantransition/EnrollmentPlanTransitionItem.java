package com.red_escuela.backend.enrollment.plantransition;

import com.red_escuela.backend.enrollment.api.ApprovalSource;
import com.red_escuela.backend.shared.domain.Grade;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.LocalDate;

@Embeddable
public record EnrollmentPlanTransitionItem(
        @Column(name = "subject_id", nullable = false) Long subjectId,
        @Column(name = "source_subject_id") Long sourceSubjectId,
        @Enumerated(EnumType.STRING) @Column(name = "outcome", nullable = false) PlanTransitionItemOutcome outcome,
        @Enumerated(EnumType.STRING) @Column(name = "approval_source") ApprovalSource approvalSource,
        @Column(name = "approved_on") LocalDate approvedOn,
        @Column(name = "grade") Grade grade,
        @Column(name = "legacy_prerequisites", nullable = false) boolean legacyPrerequisites) {
}

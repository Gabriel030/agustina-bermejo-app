package com.red_escuela.backend.enrollment.policy;

import java.time.LocalDate;

public record PlanEntryApproval(Long programSubjectId, Long subjectId, String subjectName, int credits,
                                boolean approved, LocalDate approvedOn) {
}

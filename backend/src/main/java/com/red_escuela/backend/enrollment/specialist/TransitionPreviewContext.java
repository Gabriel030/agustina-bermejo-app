package com.red_escuela.backend.enrollment.specialist;

import java.time.LocalDate;
import java.util.List;

public record TransitionPreviewContext(Long batchId, Long fromPlanId, Long toPlanId, LocalDate effectiveFrom,
                                       LocalDate today, List<Long> requiredSubjectIds) {
}

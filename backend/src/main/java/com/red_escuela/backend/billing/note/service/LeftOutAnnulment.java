package com.red_escuela.backend.billing.note.service;

import com.red_escuela.backend.billing.note.domain.WithdrawalCancellationPlan;
import com.red_escuela.backend.enrollment.api.WithdrawnEnrollmentFacts;

public record LeftOutAnnulment(WithdrawalCancellationPlan plan, WithdrawnEnrollmentFacts withdrawal) {
}

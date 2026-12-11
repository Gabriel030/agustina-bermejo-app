package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.shared.domain.Currency;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

public record ProgramEnrollmentBilling(Long id, Long studentId, Long programId, Currency currency, ProgramEnrollmentStatus status,
                                       LocalDateTime enrollmentDate, Long currentBillingTemplateId, Long cohortId, Long cohortTemplateId,
                                       LocalDate cohortCursadaStart) {

    public boolean hasCohort() {
        return cohortId != null;
    }

    public boolean isActive() {
        return status == ProgramEnrollmentStatus.ENROLLED || status == ProgramEnrollmentStatus.PAUSED;
    }

    public boolean isPaused() {
        return status == ProgramEnrollmentStatus.PAUSED;
    }

    public YearMonth entryMonth() {
        if (hasCohort()) {
            return YearMonth.from(cohortCursadaStart);
        }
        return enrollmentDate == null ? null : YearMonth.from(enrollmentDate);
    }
}

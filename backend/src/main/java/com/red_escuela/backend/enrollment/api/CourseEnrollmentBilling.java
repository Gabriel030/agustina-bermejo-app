package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.shared.domain.Currency;

import java.time.LocalDate;
import java.time.YearMonth;

public record CourseEnrollmentBilling(Long id, Long studentId, Long courseId, Currency currency, EnrollmentStatus status,
                                      Integer durationMonths, YearMonth termStart, YearMonth termEnd, LocalDate enrollmentDate) {

    public boolean termContains(YearMonth period) {
        if (termStart == null || termEnd == null) {
            return true;
        }
        return !period.isBefore(termStart) && !period.isAfter(termEnd);
    }

    public boolean canGenerateInvoice(YearMonth period, long invoicesGeneratedInTerm) {
        return termContains(period) && (durationMonths == null || invoicesGeneratedInTerm < durationMonths);
    }

    public Integer remainingInvoices(long invoicesGeneratedInTerm) {
        return durationMonths == null ? null : durationMonths - (int) invoicesGeneratedInTerm;
    }
}

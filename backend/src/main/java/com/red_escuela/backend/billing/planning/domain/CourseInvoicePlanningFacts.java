package com.red_escuela.backend.billing.planning.domain;

import com.red_escuela.backend.billing.entity.PaymentPlanCadence;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

public record CourseInvoicePlanningFacts(Long enrollmentId, YearMonth month, LocalDate today, boolean enrolled, boolean suspendedOrWithdrawn,
                                boolean hasPaymentPlan, PaymentPlanCadence cadence, YearMonth upfrontFrom, Integer upfrontScopeMonths,
                                Predicate<YearMonth> termContains, Integer durationMonths, Set<YearMonth> issuedPeriods, long issuedInTerm,
                                int recurringFeeDueDays, LocalDate issueDate, YearMonth unbilledSinceAdmission) {

    public CourseInvoicePlanningFacts(Long enrollmentId, YearMonth month, LocalDate today, boolean enrolled, boolean suspendedOrWithdrawn,
                                      boolean hasPaymentPlan, PaymentPlanCadence cadence, YearMonth upfrontFrom, Integer upfrontScopeMonths,
                                      Predicate<YearMonth> termContains, Integer durationMonths, Set<YearMonth> issuedPeriods, long issuedInTerm,
                                      int recurringFeeDueDays) {
        this(enrollmentId, month, today, enrolled, suspendedOrWithdrawn, hasPaymentPlan, cadence, upfrontFrom, upfrontScopeMonths, termContains,
                durationMonths, issuedPeriods, issuedInTerm, recurringFeeDueDays, today, null);
    }

    public CourseInvoicePlanningFacts(Long enrollmentId, YearMonth month, LocalDate today, boolean enrolled, boolean suspendedOrWithdrawn,
                                      boolean hasPaymentPlan, PaymentPlanCadence cadence, YearMonth upfrontFrom, Integer upfrontScopeMonths,
                                      Predicate<YearMonth> termContains, Integer durationMonths, Set<YearMonth> issuedPeriods, long issuedInTerm,
                                      int recurringFeeDueDays, LocalDate issueDate) {
        this(enrollmentId, month, today, enrolled, suspendedOrWithdrawn, hasPaymentPlan, cadence, upfrontFrom, upfrontScopeMonths, termContains,
                durationMonths, issuedPeriods, issuedInTerm, recurringFeeDueDays, issueDate, null);
    }

    public CourseInvoicePlanningFacts forMonth(YearMonth targetMonth, LocalDate targetToday, LocalDate targetIssueDate) {
        return new CourseInvoicePlanningFacts(enrollmentId, targetMonth, targetToday, enrolled, suspendedOrWithdrawn, hasPaymentPlan, cadence, upfrontFrom,
                upfrontScopeMonths, termContains, durationMonths, issuedPeriods, issuedInTerm, recurringFeeDueDays, targetIssueDate, unbilledSinceAdmission);
    }

    public CourseInvoicePlanningFacts withIssuedPeriods(Set<YearMonth> additionalPeriods) {
        Set<YearMonth> merged = new HashSet<>(issuedPeriods);
        long added = additionalPeriods.stream().filter(period -> merged.add(period)).count();
        return new CourseInvoicePlanningFacts(enrollmentId, month, today, enrolled, suspendedOrWithdrawn, hasPaymentPlan, cadence, upfrontFrom,
                upfrontScopeMonths, termContains, durationMonths, merged, issuedInTerm + added, recurringFeeDueDays, issueDate, unbilledSinceAdmission);
    }
}

package com.red_escuela.backend.billing.planning.service;

import com.red_escuela.backend.billing.planning.domain.CourseInvoicePlanningFacts;
import com.red_escuela.backend.billing.planning.domain.InvoicePlanningScope;
import com.red_escuela.backend.billing.planning.domain.MonthlyInvoicePlan;
import com.red_escuela.backend.billing.planning.domain.PlannedInvoice;
import com.red_escuela.backend.billing.planning.domain.ProgramInvoicePlanningFacts;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public final class FutureChargeCalendar {
    private static final String YEAR_NOT_CONFIGURED_CODE = "YEAR_NOT_CONFIGURED";

    private final ProgramMonthlyInvoicePlanner programPlanner;
    private final CourseMonthlyInvoicePlanner coursePlanner;

    public FutureChargeCalendar(ProgramMonthlyInvoicePlanner programPlanner, CourseMonthlyInvoicePlanner coursePlanner) {
        this.programPlanner = programPlanner;
        this.coursePlanner = coursePlanner;
    }

    public record FutureCharges(List<PlannedInvoice> charges, List<String> skipCodes) {

        public FutureCharges {
            charges = List.copyOf(charges);
            skipCodes = List.copyOf(skipCodes);
        }
    }

    public FutureCharges planProgramCharges(Function<YearMonth, ProgramInvoicePlanningFacts> factsLoader, YearMonth from, YearMonth to, LocalDate cutoff) {
        Map<Integer, ProgramInvoicePlanningFacts> factsByYear = new HashMap<>();
        Set<YearMonth> plannedPeriods = new HashSet<>();
        List<PlannedInvoice> charges = new ArrayList<>();
        Set<String> skipCodes = new LinkedHashSet<>();
        for (YearMonth month : emissionMonths(from, to, cutoff)) {
            LocalDate issueDate = issueDateOf(month, cutoff);
            ProgramInvoicePlanningFacts base = factsByYear.computeIfAbsent(month.getYear(), year -> factsLoader.apply(month));
            ProgramInvoicePlanningFacts facts = base.forMonth(month, issueDate, issueDate).withRecurringPeriods(plannedPeriods);
            MonthlyInvoicePlan plan = programPlanner.planInvoicesForMonth(facts, InvoicePlanningScope.MONTHLY_INSTALLMENT_ONLY);
            collect(plan, charges, plannedPeriods, skipCodes);
        }
        return new FutureCharges(charges, new ArrayList<>(skipCodes));
    }

    public FutureCharges planCourseCharges(Function<YearMonth, CourseInvoicePlanningFacts> factsLoader, YearMonth from, YearMonth to, LocalDate cutoff) {
        List<YearMonth> months = emissionMonths(from, to, cutoff);
        Set<YearMonth> plannedPeriods = new HashSet<>();
        List<PlannedInvoice> charges = new ArrayList<>();
        Set<String> skipCodes = new LinkedHashSet<>();
        if (months.isEmpty()) {
            return new FutureCharges(charges, List.of());
        }
        CourseInvoicePlanningFacts base = factsLoader.apply(months.get(0));
        for (YearMonth month : months) {
            LocalDate issueDate = issueDateOf(month, cutoff);
            CourseInvoicePlanningFacts facts = base.forMonth(month, issueDate, issueDate).withIssuedPeriods(plannedPeriods);
            collect(coursePlanner.planInvoicesForMonth(facts), charges, plannedPeriods, skipCodes);
        }
        return new FutureCharges(charges, new ArrayList<>(skipCodes));
    }

    private void collect(MonthlyInvoicePlan plan, List<PlannedInvoice> charges, Set<YearMonth> plannedPeriods, Set<String> skipCodes) {
        charges.addAll(plan.charges());
        plan.charges().forEach(charge -> plannedPeriods.add(charge.period()));
        if (plan.notConfigured()) {
            skipCodes.add(YEAR_NOT_CONFIGURED_CODE);
        } else if (plan.charges().isEmpty() && !plan.decisions().isEmpty()) {
            skipCodes.add(plan.decisions().get(plan.decisions().size() - 1).code());
        }
    }

    private List<YearMonth> emissionMonths(YearMonth from, YearMonth to, LocalDate cutoff) {
        YearMonth first = YearMonth.from(cutoff).isAfter(from) ? YearMonth.from(cutoff) : from;
        List<YearMonth> months = new ArrayList<>();
        for (YearMonth month = first; !month.isAfter(to); month = month.plusMonths(1)) {
            months.add(month);
        }
        return months;
    }

    private LocalDate issueDateOf(YearMonth month, LocalDate cutoff) {
        return month.equals(YearMonth.from(cutoff)) ? cutoff : month.atDay(1);
    }
}

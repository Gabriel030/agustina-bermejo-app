package com.red_escuela.backend.billing.planning.service;

import org.junit.jupiter.api.Tag;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.entity.PaymentPlanCadence;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.planning.TestTemplateTerms;
import com.red_escuela.backend.billing.planning.domain.CourseInvoicePlanningFacts;
import com.red_escuela.backend.billing.planning.domain.PaymentPlanCoverage;
import com.red_escuela.backend.billing.planning.domain.PlannedInvoice;
import com.red_escuela.backend.billing.planning.domain.ProgramInvoicePlanningFacts;
import com.red_escuela.backend.billing.planning.domain.YearCycles;
import com.red_escuela.backend.testsupport.TermFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-566")
@Tag("D-569")
class FutureChargeCalendarTest {
    private static final LocalDate CUTOFF = LocalDate.of(2026, 8, 10);
    private static final YearMonth AUGUST = YearMonth.of(2026, 8);

    private final FutureChargeCalendar calendar = new FutureChargeCalendar(new ProgramMonthlyInvoicePlanner(), new CourseMonthlyInvoicePlanner());

    private static ProgramYearBillingTemplate template(long id, int year, int installments) {
        Term term = TermFixtures.newTerm();
        term.setYear(year);
        term.setStartDate(LocalDateTime.of(year, 3, 1, 0, 0));
        term.setEndDate(LocalDateTime.of(year, 12, 31, 23, 59));
        ProgramYearBillingTemplate template = new ProgramYearBillingTemplate();
        template.setId(id);
        template.setTerm(term);
        TestTemplateTerms.setRecurringFeeInvoicesCount(template, installments);
        TestTemplateTerms.configureEnrollmentFees(template, 1, 2, null);
        return template;
    }

    private record ProgramScenario(List<ProgramYearBillingTemplate> templates, boolean completed, boolean paused, PaymentPlanCadence cadence, Set<YearMonth> issued) {
        static ProgramScenario with(ProgramYearBillingTemplate... templates) {
            return new ProgramScenario(List.of(templates), false, false, PaymentPlanCadence.MONTHLY, Set.of());
        }

        ProgramScenario markCompleted() {
            return new ProgramScenario(templates, true, paused, cadence, issued);
        }

        ProgramScenario markPaused() {
            return new ProgramScenario(templates, completed, true, cadence, issued);
        }

        ProgramScenario cadence(PaymentPlanCadence value) {
            return new ProgramScenario(templates, completed, paused, value, issued);
        }

        ProgramScenario issued(YearMonth... periods) {
            return new ProgramScenario(templates, completed, paused, cadence, Set.of(periods));
        }

        ProgramInvoicePlanningFacts factsAt(YearMonth month) {
            YearCycles cycles = new YearCycles(templates.stream().map(t -> TestTemplateTerms.cycleOf(t, month.getYear())).toList(), null);
            return new ProgramInvoicePlanningFacts(1L, month, CUTOFF, true, false, completed, paused, false, null, PaymentPlanCoverage.ofCadence(cadence), true, cycles, List.of(), issued, Map.of(),
                    null, null, null, CUTOFF);
        }
    }

    private List<YearMonth> periodsOf(FutureChargeCalendar.FutureCharges charges) {
        return charges.charges().stream().map(PlannedInvoice::period).toList();
    }

    @Test
    void projectsOneInstallmentPerRemainingMonthOfTheLectiveYear() {
        ProgramScenario scenario = ProgramScenario.with(template(1, 2026, 10)).issued(YearMonth.of(2026, 3), YearMonth.of(2026, 4), YearMonth.of(2026, 5),
                YearMonth.of(2026, 6), YearMonth.of(2026, 7));

        FutureChargeCalendar.FutureCharges result = calendar.planProgramCharges(scenario::factsAt, AUGUST, YearMonth.of(2026, 12), CUTOFF);

        assertThat(periodsOf(result)).containsExactly(AUGUST, YearMonth.of(2026, 9), YearMonth.of(2026, 10), YearMonth.of(2026, 11), YearMonth.of(2026, 12));
        assertThat(result.charges()).allSatisfy(charge -> assertThat(charge.kind()).isEqualTo(FeeType.MONTHLY_INSTALLMENT));
    }

    @Test
    void installmentCapCountsEveryProjectedPeriodSequentially() {
        ProgramScenario scenario = ProgramScenario.with(template(1, 2026, 10)).issued(YearMonth.of(2026, 3), YearMonth.of(2026, 4), YearMonth.of(2026, 5),
                YearMonth.of(2026, 6), YearMonth.of(2026, 7), YearMonth.of(2026, 8), YearMonth.of(2026, 9), YearMonth.of(2026, 10));

        FutureChargeCalendar.FutureCharges result = calendar.planProgramCharges(scenario::factsAt, YearMonth.of(2026, 11), YearMonth.of(2026, 12), CUTOFF);

        assertThat(periodsOf(result)).containsExactly(YearMonth.of(2026, 11), YearMonth.of(2026, 12));
    }

    @Test
    void installmentCapStopsProjectionOnceReached() {
        ProgramScenario scenario = ProgramScenario.with(template(1, 2026, 6)).issued(YearMonth.of(2026, 3), YearMonth.of(2026, 4), YearMonth.of(2026, 5),
                YearMonth.of(2026, 6), YearMonth.of(2026, 7));

        FutureChargeCalendar.FutureCharges result = calendar.planProgramCharges(scenario::factsAt, AUGUST, YearMonth.of(2026, 12), CUTOFF);

        assertThat(periodsOf(result)).containsExactly(AUGUST);
    }

    @Test
    void alreadyIssuedPeriodsAreNeverProjectedAgain() {
        ProgramScenario scenario = ProgramScenario.with(template(1, 2026, 10)).issued(AUGUST);

        FutureChargeCalendar.FutureCharges result = calendar.planProgramCharges(scenario::factsAt, AUGUST, YearMonth.of(2026, 9), CUTOFF);

        assertThat(periodsOf(result)).containsExactly(YearMonth.of(2026, 9));
    }

    @Test
    void graduatedStudentHasNoFutureChargesAndIsReportedAsSkipped() {
        ProgramScenario scenario = ProgramScenario.with(template(1, 2026, 10)).markCompleted();

        FutureChargeCalendar.FutureCharges result = calendar.planProgramCharges(scenario::factsAt, AUGUST, YearMonth.of(2026, 12), CUTOFF);

        assertThat(result.charges()).isEmpty();
        assertThat(result.skipCodes()).containsExactly("PLAN_COMPLETED");
    }

    @Test
    void pausedEnrollmentIsNotProjected() {
        ProgramScenario scenario = ProgramScenario.with(template(1, 2026, 10)).markPaused();

        FutureChargeCalendar.FutureCharges result = calendar.planProgramCharges(scenario::factsAt, AUGUST, YearMonth.of(2026, 12), CUTOFF);

        assertThat(result.charges()).isEmpty();
    }

    @Test
    void annualUpfrontPlanDoesNotProjectMonthlyInstallments() {
        ProgramScenario scenario = ProgramScenario.with(template(1, 2026, 10)).cadence(PaymentPlanCadence.ANNUAL_UPFRONT);

        FutureChargeCalendar.FutureCharges result = calendar.planProgramCharges(scenario::factsAt, AUGUST, YearMonth.of(2026, 12), CUTOFF);

        assertThat(result.charges()).isEmpty();
    }

    @Test
    void annualUpfrontAwaitingPaymentPeriodsAreNotProjected() {
        ProgramScenario scenario = ProgramScenario.with(template(1, 2026, 10));
        FutureChargeCalendar.FutureCharges result = calendar.planProgramCharges(month -> {
            ProgramInvoicePlanningFacts facts = scenario.factsAt(month);
            return new ProgramInvoicePlanningFacts(facts.enrollmentId(), facts.month(), facts.today(), true, false, false, false, false, null, PaymentPlanCoverage.ofCadence(PaymentPlanCadence.MONTHLY), true,
                    facts.cycles(), List.of(), Set.of(), Map.of(), null, null, null, CUTOFF, Set.of(YearMonth.of(2026, 9)));
        }, AUGUST, YearMonth.of(2026, 10), CUTOFF);

        assertThat(periodsOf(result)).containsExactly(AUGUST, YearMonth.of(2026, 10));
    }

    @Test
    void monthsWithoutConfiguredLectiveYearAreSkippedAndCounted() {
        ProgramScenario scenario = ProgramScenario.with(template(1, 2026, 10));

        FutureChargeCalendar.FutureCharges result = calendar.planProgramCharges(scenario::factsAt, YearMonth.of(2026, 12), YearMonth.of(2027, 3), CUTOFF);

        assertThat(periodsOf(result)).containsExactly(YearMonth.of(2026, 12));
        assertThat(result.skipCodes()).contains("YEAR_NOT_CONFIGURED");
    }

    @Test
    void monthsBeforeTheCutoffMonthAreNotPlanned() {
        ProgramScenario scenario = ProgramScenario.with(template(1, 2026, 10));

        FutureChargeCalendar.FutureCharges result = calendar.planProgramCharges(scenario::factsAt, YearMonth.of(2026, 5), YearMonth.of(2026, 8), CUTOFF);

        assertThat(periodsOf(result)).containsExactly(AUGUST);
    }

    @Test
    void dueDateOfTheCurrentMonthUsesTheCutoffAsIssueDateAndFutureMonthsTheFirstDay() {
        ProgramScenario scenario = ProgramScenario.with(template(1, 2026, 10));

        FutureChargeCalendar.FutureCharges result = calendar.planProgramCharges(scenario::factsAt, AUGUST, YearMonth.of(2026, 9), CUTOFF);

        assertThat(result.charges().get(0).priceDate()).isEqualTo(CUTOFF);
        assertThat(result.charges().get(1).priceDate()).isEqualTo(LocalDate.of(2026, 9, 1));
        assertThat(result.charges().get(1).dueDate()).isAfterOrEqualTo(LocalDate.of(2026, 9, 1));
    }

    private static final Predicate<YearMonth> SEPT_TO_NOV = month -> !month.isBefore(YearMonth.of(2026, 9)) && !month.isAfter(YearMonth.of(2026, 11));

    private CourseInvoicePlanningFacts courseFacts(YearMonth month, PaymentPlanCadence cadence, YearMonth upfrontFrom, Integer scope) {
        return new CourseInvoicePlanningFacts(1L, month, CUTOFF, true, false, true, cadence, upfrontFrom, scope, SEPT_TO_NOV, 3, Set.of(), 0, 10, CUTOFF);
    }

    @Test
    void monthlyCourseIsProjectedOnlyInsideTheTerm() {
        FutureChargeCalendar.FutureCharges result = calendar.planCourseCharges(month -> courseFacts(month, PaymentPlanCadence.MONTHLY, null, null), AUGUST,
                YearMonth.of(2026, 12), CUTOFF);

        assertThat(periodsOf(result)).containsExactly(YearMonth.of(2026, 9), YearMonth.of(2026, 10), YearMonth.of(2026, 11));
    }

    @Test
    void upfrontCourseProjectsItsWholeScopeOnceAndNeverAgain() {
        FutureChargeCalendar.FutureCharges result = calendar.planCourseCharges(
                month -> courseFacts(month, PaymentPlanCadence.ANNUAL_UPFRONT, YearMonth.of(2026, 9), 3), AUGUST, YearMonth.of(2026, 12), CUTOFF);

        assertThat(periodsOf(result)).containsExactly(YearMonth.of(2026, 9), YearMonth.of(2026, 10), YearMonth.of(2026, 11));
        assertThat(result.charges()).allSatisfy(charge -> assertThat(charge.upfront()).isTrue());
    }

    @Test
    void courseWithoutPaymentPlanIsSkipped() {
        FutureChargeCalendar.FutureCharges result = calendar.planCourseCharges(
                month -> new CourseInvoicePlanningFacts(1L, month, CUTOFF, true, false, false, null, null, null, SEPT_TO_NOV, 3, Set.of(), 0, 10, CUTOFF), AUGUST,
                YearMonth.of(2026, 12), CUTOFF);

        assertThat(result.charges()).isEmpty();
        assertThat(result.skipCodes()).hasSize(1);
    }
}

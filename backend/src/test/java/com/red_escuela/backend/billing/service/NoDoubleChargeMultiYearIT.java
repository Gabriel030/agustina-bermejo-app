package com.red_escuela.backend.billing.service;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.billing.entity.PaymentPlanCadence;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunTrigger;
import com.red_escuela.backend.billing.run.service.MonthlyInvoiceRunExecutor;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-001")
@Tag("D-010")
@Tag("D-032")
@Tag("D-160")
@Tag("D-458")
@com.red_escuela.backend.testsupport.SlowTest(reason = "walks three lective years month by month running the monthly job several times per month", maxSeconds = 300)
class NoDoubleChargeMultiYearIT extends AbstractInvoiceSequenceTest {

    private static final YearMonth FIRST = YearMonth.of(2025, 1);
    private static final YearMonth LAST = YearMonth.of(2027, 12);

    @Autowired
    private MonthlyInvoiceRunExecutor executor;

    private record Fleet(Career career, Year y25, Year y26, Year y27, Long marchEnrollment, Long augustEnrollment) {
    }

    private Fleet newFleet() {
        Career career = newCareer();
        Year y25 = newYear(career, 2025, 10, 1, 2, null);
        Year y26 = newYear(career, 2026, 10, 1, 2, null);
        Year y27 = newYear(career, 2027, 10, 1, 2, null);
        Long marchCohort = newCohort(y25, CohortIntake.FIRST, date(2025, 3, 3));
        Long augustCohort = newCohort(y25, CohortIntake.SECOND, date(2025, 8, 4));
        today(date(2025, 1, 15));
        Long march = newEnrollment(career, marchCohort, PaymentPlanCadence.MONTHLY, FIRST, date(2025, 1, 15));
        issueEntryFee(march);
        today(date(2025, 7, 20));
        Long august = newEnrollment(career, augustCohort, PaymentPlanCadence.MONTHLY, YearMonth.of(2025, 7), date(2025, 7, 20));
        issueEntryFee(august);
        return new Fleet(career, y25, y26, y27, march, august);
    }

    private void assertNothingIsChargedTwice(Fleet fleet) {
        assertThat(invariantChecker.aStudentIsChargedEachConceptOnlyOncePerProgramAndPeriod()).isEmpty();
        assertInvariants(fleet.marchEnrollment(), fleet.y25(), fleet.y26(), fleet.y27());
        assertInvariants(fleet.augustEnrollment(), fleet.y25(), fleet.y26(), fleet.y27());
        invariantChecker.assertAllBillingInvariantsHold();
    }

    private void assertExpectedSequences(Fleet fleet) {
        assertThat(sequence(fleet.marchEnrollment())).isEqualTo(expected(
                "M2025-03", "C2025-03..2025-12", "M2026-02", "C2026-03..2026-12", "M2027-02", "C2027-03..2027-12"));
        assertThat(sequence(fleet.augustEnrollment())).isEqualTo(expected(
                "M2025-08", "C2025-08..2025-12", "M2026-02", "C2026-03..2026-12", "M2027-02", "C2027-03..2027-12"));
    }

    @Test
    void threeLectiveYearsOfBothIntakesChargeEachConceptOncePerStudentWhenTheJobRunsThreeTimesInARow() {
        Fleet fleet = newFleet();

        for (YearMonth month = FIRST; !month.isAfter(LAST); month = month.plusMonths(1)) {
            today(month.atDay(1));
            job.run();
            job.run();
            assertThat(invariantChecker.aStudentIsChargedEachConceptOnlyOncePerProgramAndPeriod()).isEmpty();
        }

        assertExpectedSequences(fleet);
        assertNothingIsChargedTwice(fleet);
    }

    @Test
    void twoThreadsRunningTheMonthlyJobAtTheSameTimeEveryMonthOfTheThreeYearsChargeEachConceptOnce() throws Exception {
        Fleet fleet = newFleet();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            for (YearMonth month = FIRST; !month.isAfter(LAST); month = month.plusMonths(1)) {
                today(month.atDay(1));
                job.completeTheNightOf(month.atDay(1));
                runTwoThreadsAtOnce(pool, month);
                assertThat(invariantChecker.aStudentIsChargedEachConceptOnlyOncePerProgramAndPeriod()).isEmpty();
                job.run();
            }
        } finally {
            pool.shutdownNow();
        }

        assertExpectedSequences(fleet);
        assertNothingIsChargedTwice(fleet);
    }

    @Test
    void twoThreadsRunningTheMonthlyJobAtTheSameTimeLeaveOneCompleteRealRunWithoutRerunningTheJob() throws Exception {
        deleteEveryMonthlyRunLeftByOtherTests();
        Fleet fleet = newFleet();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            for (YearMonth month = FIRST; !month.isAfter(LAST); month = month.plusMonths(1)) {
                today(month.atDay(1));
                job.completeTheNightOf(month.atDay(1));
                runTwoThreadsAtOnce(pool, month);
                assertThat(realRunStatusesOf(month)).as("real runs of %s", month).containsExactly("COMPLETED");
                assertThat(failedItemsOf(month)).as("failed items of %s", month).isZero();
                assertThat(invariantChecker.aStudentIsChargedEachConceptOnlyOncePerProgramAndPeriod()).isEmpty();
            }
        } finally {
            pool.shutdownNow();
        }

        assertExpectedSequences(fleet);
        assertNothingIsChargedTwice(fleet);
    }

    private void deleteEveryMonthlyRunLeftByOtherTests() {
        jdbcTemplate.update("delete from monthly_invoice_run_item_attempt");
        jdbcTemplate.update("delete from monthly_invoice_run_item");
        jdbcTemplate.update("delete from monthly_invoice_run");
    }

    private List<String> realRunStatusesOf(YearMonth month) {
        return jdbcTemplate.queryForList("select status from monthly_invoice_run where period = ? and mode = 'REAL'", String.class, month.atDay(1));
    }

    private Integer failedItemsOf(YearMonth month) {
        return jdbcTemplate.queryForObject("""
                select count(*) from monthly_invoice_run_item i join monthly_invoice_run r on r.id = i.monthly_invoice_run_id
                where r.period = ? and r.mode = 'REAL' and i.result in ('FAILED', 'RETRIES_EXHAUSTED')
                """, Integer.class, month.atDay(1));
    }

    @Test
    void replacementRunsOfPastMonthsNeverReissueAnInstallmentAlreadyIssued() {
        Fleet fleet = newFleet();
        runEveryMonth(FIRST, YearMonth.of(2025, 12), () -> { });
        List<String> before = sequence(fleet.marchEnrollment());
        List<Long> idsBefore = jdbcTemplate.queryForList("select id from invoice order by id", Long.class);

        for (YearMonth month = FIRST; !month.isAfter(YearMonth.of(2025, 12)); month = month.plusMonths(1)) {
            job.run(month);
        }

        assertThat(sequence(fleet.marchEnrollment())).isEqualTo(before);
        assertThat(jdbcTemplate.queryForList("select id from invoice order by id", Long.class)).isEqualTo(idsBefore);
        assertThat(periods(fleet.marchEnrollment(), FeeType.MONTHLY_INSTALLMENT)).doesNotHaveDuplicates();
        assertNothingIsChargedTwice(fleet);
    }

    private void runTwoThreadsAtOnce(ExecutorService pool, YearMonth month) throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        LocalDate today = month.atDay(1);
        List<Future<?>> futures = List.of(
                pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return executor.runMonthlyInvoicesOfPeriod(month, today, MonthlyInvoiceRunTrigger.SCHEDULED);
                }),
                pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return executor.runMonthlyInvoicesOfPeriod(month, today, MonthlyInvoiceRunTrigger.SCHEDULED);
                }));
        ready.await();
        go.countDown();
        for (Future<?> future : futures) {
            future.get();
        }
    }
}

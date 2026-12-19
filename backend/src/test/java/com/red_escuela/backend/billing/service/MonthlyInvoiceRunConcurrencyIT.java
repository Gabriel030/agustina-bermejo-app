package com.red_escuela.backend.billing.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.billing.entity.PaymentPlanCadence;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRun;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunItem;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunItemResult;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunStatus;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunTrigger;
import com.red_escuela.backend.billing.run.repository.MonthlyInvoiceRunItemRepository;
import com.red_escuela.backend.billing.run.repository.MonthlyInvoiceRunRepository;
import com.red_escuela.backend.billing.run.service.MonthlyInvoiceRunExecutor;
import com.red_escuela.backend.config.ConcurrentRace;
import com.red_escuela.backend.config.ConcurrentRace.Outcome;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;

class MonthlyInvoiceRunConcurrencyIT extends AbstractInvoiceSequenceScenarioTest {

    private static final LocalDate FIRST_DAY = date(2026, 4, 1);
    private static final YearMonth APRIL = YearMonth.of(2026, 4);

    @Autowired
    private MonthlyInvoiceRunExecutor executor;
    @Autowired
    private MonthlyInvoiceRunRepository runRepository;
    @Autowired
    private MonthlyInvoiceRunItemRepository itemRepository;

    private Long enrollment;

    @BeforeEach
    void forgetPreviousRunsAndPersistAnEnrollment() {
        jdbcTemplate.update("delete from monthly_invoice_run_item");
        jdbcTemplate.update("delete from monthly_invoice_run");
        Career career = newCareer();
        Year year = newYear(career, 2026, 10, 1, 2, null);
        Long cohort = newCohort(year, CohortIntake.FIRST, date(2026, 3, 1));
        today(FIRST_DAY);
        enrollment = newEnrollment(career, cohort, PaymentPlanCadence.MONTHLY, APRIL, date(2026, 3, 10));
        job.completeTheNightOf(FIRST_DAY);
    }

    @RepeatedTest(5)
    void twoScheduledTriggersOfTheSamePeriodStartOneRunAndIssueEachInvoiceOnce() throws Exception {
        List<Outcome<Optional<MonthlyInvoiceRun>>> outcomes = ConcurrentRace.run(List.of(
                trigger(MonthlyInvoiceRunTrigger.SCHEDULED), trigger(MonthlyInvoiceRunTrigger.SCHEDULED)));

        assertOneRunIssuedEachInvoiceOnce(outcomes);
    }

    @RepeatedTest(5)
    void aScheduledAndAManualTriggerOfTheSamePeriodStartOneRunAndIssueEachInvoiceOnce() throws Exception {
        List<Outcome<Optional<MonthlyInvoiceRun>>> outcomes = ConcurrentRace.run(List.of(
                trigger(MonthlyInvoiceRunTrigger.SCHEDULED), trigger(MonthlyInvoiceRunTrigger.MANUAL)));

        assertOneRunIssuedEachInvoiceOnce(outcomes);
    }

    private Callable<Optional<MonthlyInvoiceRun>> trigger(MonthlyInvoiceRunTrigger trigger) {
        return () -> executor.runMonthlyInvoicesOnIssuanceDay(FIRST_DAY, trigger);
    }

    private void assertOneRunIssuedEachInvoiceOnce(List<Outcome<Optional<MonthlyInvoiceRun>>> outcomes) {
        assertThat(outcomes).allMatch(Outcome::succeeded);
        assertThat(outcomes).filteredOn(outcome -> outcome.value().isPresent()).hasSize(1);
        List<MonthlyInvoiceRun> runs = runRepository.findByPeriodOrderByIdAsc(APRIL.atDay(1));
        assertThat(runs).hasSize(1);
        assertThat(runs.get(0).getStatus()).isEqualTo(MonthlyInvoiceRunStatus.COMPLETED);
        List<MonthlyInvoiceRunItem> items = itemRepository.findByMonthlyInvoiceRunIdOrderByIdAsc(runs.get(0).getId()).stream()
                .filter(candidate -> candidate.getEnrollmentId().equals(enrollment)).toList();
        assertThat(items).hasSize(1);
        assertThat(items.get(0).getResult()).isEqualTo(MonthlyInvoiceRunItemResult.ISSUED);
        assertThat(items.get(0).getInvoiceIds()).isNotEmpty().doesNotHaveDuplicates();
        assertThat(sequence(enrollment)).hasSameSizeAs(items.get(0).getInvoiceIds());
        assertThat(jdbcTemplate.queryForObject("select count(*) from monthly_invoice_run where period = ? and mode = 'REAL' and status <> 'FAILED'", Integer.class, APRIL.atDay(1))).isEqualTo(1);
    }
}

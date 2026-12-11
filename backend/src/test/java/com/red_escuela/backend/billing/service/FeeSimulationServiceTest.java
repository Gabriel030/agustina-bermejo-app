package com.red_escuela.backend.billing.service;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.billing.entity.PaymentPlanCadence;
import com.red_escuela.backend.billing.invoice.domain.DiscountType;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.issuing.DiscountSimulationEntry;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingSimulation;
import com.red_escuela.backend.billing.invoice.operation.IssuingScenarioFactory;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRun;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunTrigger;
import com.red_escuela.backend.billing.run.service.MonthlyInvoiceRunExecutor;
import com.red_escuela.backend.billing.simulation.service.FeeSimulationService;
import com.red_escuela.backend.billing.simulation.service.FeeSimulationService.FeeSimulation;
import com.red_escuela.backend.billing.simulation.service.FeeSimulationService.SimulatedCharge;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Percentage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-129")
@Tag("D-295")
@Tag("D-323")
@Tag("D-547")
class FeeSimulationServiceTest extends AbstractInvoiceSequenceTest {
    private static final YearMonth APRIL = YearMonth.of(2026, 4);

    @Autowired
    private FeeSimulationService simulationService;
    @Autowired
    private IssuingScenarioFactory factory;
    @Autowired
    private MonthlyInvoiceRunExecutor executor;

    private Career career;
    private Long enrollmentId;

    @BeforeEach
    void enrollAStudentOfTheAprilCohort() {
        job.ensureAnIssuanceConfigurationExists();
        career = newCareer();
        Year year = newYear(career, 2026, 10, 1, 2, null);
        Long cohort = newCohort(year, CohortIntake.FIRST, date(2026, 3, 1));
        today(date(2026, 3, 25));
        enrollmentId = newEnrollment(career, cohort, PaymentPlanCadence.MONTHLY, APRIL, date(2026, 3, 10));
    }

    private void grantScholarshipAndCohortPromotion() {
        Long studentId = jdbcTemplate.queryForObject("select student_id from program_enrollment where id = ?", Long.class, enrollmentId);
        IssuingScenarioFactory.Offering offering = new IssuingScenarioFactory.Offering(career.programId(), career.directorId(), career.institutionId(), Currency.ARS);
        IssuingScenarioFactory.Learner learner = new IssuingScenarioFactory.Learner(studentId, enrollmentId, null);
        factory.grantScholarship(offering, learner, Percentage.ofPoints(new BigDecimal("30")), APRIL, APRIL);
        factory.acquireCohortPromotion(offering, learner, FeeType.MONTHLY_INSTALLMENT, Percentage.ofPoints(new BigDecimal("8")), null);
    }

    private SimulatedCharge monthlyInstallmentOf(FeeSimulation simulation) {
        return simulation.charges().stream().filter(charge -> charge.feeType() == FeeType.MONTHLY_INSTALLMENT).findFirst().orElseThrow();
    }

    private Map<String, String> fingerprintOfEveryTable() {
        Map<String, String> fingerprints = new TreeMap<>();
        List<String> tables = jdbcTemplate.queryForList("""
                select table_name from information_schema.tables
                where table_schema = current_schema() and table_type = 'BASE TABLE' and table_name not like 'flyway%' and table_name not like 'shedlock%'
                """, String.class);
        for (String table : tables) {
            fingerprints.put(table, jdbcTemplate.queryForObject(
                    "select count(*) || ':' || coalesce(md5(string_agg(t::text, '|' order by t::text)), '') from \"" + table + "\" t", String.class));
        }
        return fingerprints;
    }

    @Test
    void theScholarshipWinsOverTheCohortPromotionAndTheSimulationChangesNothing() {
        grantScholarshipAndCohortPromotion();
        Map<String, String> before = fingerprintOfEveryTable();

        FeeSimulation simulation = simulationService.simulateProgramEnrollmentMonth(enrollmentId, APRIL);

        assertThat(fingerprintOfEveryTable()).isEqualTo(before);
        InvoiceIssuingSimulation.InvoiceWouldBeIssued result = (InvoiceIssuingSimulation.InvoiceWouldBeIssued) monthlyInstallmentOf(simulation).simulation();
        assertThat(result.discounts()).extracting(entry -> entry.candidate().discountType(), DiscountSimulationEntry::winner)
                .containsExactlyInAnyOrder(org.assertj.core.groups.Tuple.tuple(DiscountType.SCHOLARSHIP, true), org.assertj.core.groups.Tuple.tuple(DiscountType.COHORT_PROMOTION, false));
        assertThat(result.discounts()).filteredOn(entry -> !entry.winner()).extracting(DiscountSimulationEntry::discardCode).containsExactly("DISCOUNT_OUTBID_BY_A_BETTER_ONE");
    }

    @Test
    void theSimulatedAmountAndDueDateAreTheOnesThatTheMonthlyRunThenIssuesEvenIfSimulatedBeforeThePeriod() {
        grantScholarshipAndCohortPromotion();
        FeeSimulation simulation = simulationService.simulateProgramEnrollmentMonth(enrollmentId, APRIL);
        InvoiceIssuingSimulation.InvoiceWouldBeIssued simulated = (InvoiceIssuingSimulation.InvoiceWouldBeIssued) monthlyInstallmentOf(simulation).simulation();

        today(date(2026, 4, 1));
        jdbcTemplate.update("insert into nightly_billing_run (business_date, status, trigger, started_at, finished_at) values (?, 'COMPLETED', 'SCHEDULED', ?, ?) on conflict (business_date) do nothing",
                date(2026, 4, 1), LocalDateTime.of(2026, 4, 1, 3, 0), LocalDateTime.of(2026, 4, 1, 3, 30));
        executor.runMonthlyInvoicesOfPeriod(APRIL, date(2026, 4, 1), MonthlyInvoiceRunTrigger.SCHEDULED).orElseThrow();

        BigDecimal issued = jdbcTemplate.queryForObject("""
                select sum(i.total) from invoice i join invoice_line l on l.invoice_id = i.id
                where l.program_enrollment_id = ? and l.fee_type = 'MONTHLY_INSTALLMENT' and l.period = ?
                """, BigDecimal.class, enrollmentId, java.sql.Date.valueOf(APRIL.atDay(1)));
        assertThat(simulated.total().value().amount()).isEqualByComparingTo(issued);
        java.time.LocalDate issuedDueDate = jdbcTemplate.queryForObject("""
                select i.due_date from invoice i join invoice_line l on l.invoice_id = i.id
                where l.program_enrollment_id = ? and l.fee_type = 'MONTHLY_INSTALLMENT' and l.period = ?
                """, java.time.LocalDate.class, enrollmentId, java.sql.Date.valueOf(APRIL.atDay(1)));
        assertThat(monthlyInstallmentOf(simulation).dueDate()).isEqualTo(issuedDueDate);
    }

    @Test
    void withoutDiscountsTheChargeKeepsItsPriceAndListsNoCompetitors() {
        FeeSimulation simulation = simulationService.simulateProgramEnrollmentMonth(enrollmentId, APRIL);

        InvoiceIssuingSimulation.InvoiceWouldBeIssued result = (InvoiceIssuingSimulation.InvoiceWouldBeIssued) monthlyInstallmentOf(simulation).simulation();
        assertThat(result.discounts()).isEmpty();
        assertThat(result.total()).isEqualTo(result.priceWithMarketing());
    }
}

package com.red_escuela.backend.billing.service;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinition;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionDraft;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionStatus;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionType;
import com.red_escuela.backend.billing.discount.domain.EarlyPaymentSimulation;
import com.red_escuela.backend.billing.discount.repository.DiscountDefinitionRepository;
import com.red_escuela.backend.billing.entity.PaymentPlanCadence;
import com.red_escuela.backend.billing.invoice.domain.DiscountType;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.billing.invoice.domain.issuing.DiscountSimulationEntry;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingSimulation;
import com.red_escuela.backend.billing.invoice.operation.IssuingScenarioFactory;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRun;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunTrigger;
import com.red_escuela.backend.billing.run.service.MonthlyInvoiceRunExecutor;
import com.red_escuela.backend.billing.simulation.domain.HypotheticalPayment;
import com.red_escuela.backend.billing.simulation.service.FeeSimulationService;
import com.red_escuela.backend.billing.simulation.service.FeeSimulationService.FeeSimulation;
import com.red_escuela.backend.billing.simulation.service.FeeSimulationService.SimulatedCharge;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.MonetaryAdjustment;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.domain.statemachine.StatusChangeActor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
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
    @Autowired
    private DiscountDefinitionRepository definitionRepository;
    @Autowired
    private TransactionTemplate transactionTemplate;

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

    @AfterEach
    void closeEarlyPaymentRules() {
        transactionTemplate.executeWithoutResult(status -> definitionRepository
                .findByDiscountTypeAndStatusOrderByIdAsc(DiscountDefinitionType.EARLY_PAYMENT, DiscountDefinitionStatus.ACTIVE).forEach(definition -> {
                    definition.closeDiscountDefinition("cleanup", StatusChangeActor.ofProcess("TEST"), Instant.now());
                    definitionRepository.save(definition);
                }));
    }

    private void publishEarlyPayment(String points, int limitDay) {
        DiscountDefinitionDraft draft = new DiscountDefinitionDraft("Pronto pago " + points, DiscountDefinitionType.EARLY_PAYMENT, InvoiceType.MONTHLY_INSTALLMENT,
                new MonetaryAdjustment.Proportional(Percentage.ofPoints(new BigDecimal(points))), null, date(2026, 1, 1), null, 1, null, null, null, null, null, null, null,
                limitDay);
        definitionRepository.save(DiscountDefinition.publishDiscountDefinition(draft, career.directorId(), Instant.now()));
    }

    private FeeSimulationService.SimulatedCharge installmentPaidOn(HypotheticalPayment payment) {
        return monthlyInstallmentOf(simulationService.simulateProgramEnrollmentMonth(enrollmentId, APRIL, payment));
    }

    private NonNegativeMoney priceWithMarketingOf(FeeSimulationService.SimulatedCharge charge) {
        return ((InvoiceIssuingSimulation.InvoiceWouldBeIssued) charge.simulation()).priceWithMarketing();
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

        FeeSimulation simulation = simulationService.simulateProgramEnrollmentMonth(enrollmentId, APRIL, HypotheticalPayment.none());

        assertThat(fingerprintOfEveryTable()).isEqualTo(before);
        InvoiceIssuingSimulation.InvoiceWouldBeIssued result = (InvoiceIssuingSimulation.InvoiceWouldBeIssued) monthlyInstallmentOf(simulation).simulation();
        assertThat(result.discounts()).extracting(entry -> entry.candidate().discountType(), DiscountSimulationEntry::winner)
                .containsExactlyInAnyOrder(org.assertj.core.groups.Tuple.tuple(DiscountType.SCHOLARSHIP, true), org.assertj.core.groups.Tuple.tuple(DiscountType.COHORT_PROMOTION, false));
        assertThat(result.discounts()).filteredOn(entry -> !entry.winner()).extracting(DiscountSimulationEntry::discardCode).containsExactly("DISCOUNT_OUTBID_BY_A_BETTER_ONE");
    }

    @Test
    void theSimulatedAmountDueDateAndAppliedDiscountAreTheOnesThatTheMonthlyRunThenIssuesEvenIfSimulatedBeforeThePeriod() {
        grantScholarshipAndCohortPromotion();
        publishEarlyPayment("50", 1);
        EarlyPaymentSimulation early = installmentPaidOn(HypotheticalPayment.on(date(2026, 4, 1))).earlyPayment();
        FeeSimulation simulation = simulationService.simulateProgramEnrollmentMonth(enrollmentId, APRIL, HypotheticalPayment.none());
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
        BigDecimal lineDiscount = jdbcTemplate.queryForObject("""
                select sum(l.discount_amount) from invoice_line l
                where l.program_enrollment_id = ? and l.fee_type = 'MONTHLY_INSTALLMENT' and l.period = ?
                """, BigDecimal.class, enrollmentId, java.sql.Date.valueOf(APRIL.atDay(1)));
        assertThat(early.appliedDiscount().value().amount()).isEqualByComparingTo(lineDiscount);
    }

    @Test
    void withoutDiscountsTheChargeKeepsItsPriceAndListsNoCompetitors() {
        FeeSimulation simulation = simulationService.simulateProgramEnrollmentMonth(enrollmentId, APRIL, HypotheticalPayment.none());

        InvoiceIssuingSimulation.InvoiceWouldBeIssued result = (InvoiceIssuingSimulation.InvoiceWouldBeIssued) monthlyInstallmentOf(simulation).simulation();
        assertThat(result.discounts()).isEmpty();
        assertThat(result.total()).isEqualTo(result.priceWithMarketing());
    }

    @Test
    void givenNoHypotheticalPayment_whenSimulating_thenThereIsNoEarlyPaymentEntry() {
        publishEarlyPayment("10", 28);

        assertThat(installmentPaidOn(HypotheticalPayment.none()).earlyPayment()).isNull();
    }

    @Test
    @Tag("D-577")
    void givenPaymentOnTheLimitDay_whenSimulating_thenTheEarlyPaymentAppliesAndTheCreditIsItsSaving() {
        publishEarlyPayment("10", 1);
        NonNegativeMoney price = priceWithMarketingOf(installmentPaidOn(HypotheticalPayment.none()));

        EarlyPaymentSimulation early = installmentPaidOn(HypotheticalPayment.on(date(2026, 4, 1))).earlyPayment();

        assertThat(early.applies()).isTrue();
        assertThat(early.credit()).isEqualTo(price.times(Percentage.ofPoints(new BigDecimal("10"))));
    }

    @Test
    @Tag("D-577")
    void givenPaymentTheDayAfterTheLimitDay_whenSimulating_thenItIsDiscardedAfterLimitDay() {
        publishEarlyPayment("10", 1);

        EarlyPaymentSimulation early = installmentPaidOn(HypotheticalPayment.on(date(2026, 4, 2))).earlyPayment();

        assertThat(early.discardCode()).isEqualTo(EarlyPaymentSimulation.AFTER_LIMIT_DAY);
    }

    @Test
    @Tag("D-577")
    void givenPaymentAfterTheDueDate_whenSimulating_thenItIsDiscardedAsOverdue() {
        publishEarlyPayment("10", 28);
        LocalDate dueDate = installmentPaidOn(HypotheticalPayment.none()).dueDate();

        EarlyPaymentSimulation early = installmentPaidOn(HypotheticalPayment.on(dueDate.plusDays(1))).earlyPayment();

        assertThat(early.discardCode()).isEqualTo(EarlyPaymentSimulation.INSTALLMENT_OVERDUE);
    }

    @Test
    @Tag("D-577")
    void givenAScholarshipThatSavesMore_whenSimulating_thenTheEarlyPaymentIsDiscardedAsNotBetter() {
        grantScholarshipAndCohortPromotion();
        publishEarlyPayment("10", 1);

        EarlyPaymentSimulation early = installmentPaidOn(HypotheticalPayment.on(date(2026, 4, 1))).earlyPayment();

        assertThat(early.discardCode()).isEqualTo(EarlyPaymentSimulation.NOT_BETTER_THAN_APPLIED);
    }

    @Test
    @Tag("D-577")
    void givenAScholarshipThatSavesLess_whenSimulating_thenTheCreditIsOnlyTheDifference() {
        grantScholarshipAndCohortPromotion();
        publishEarlyPayment("50", 1);
        FeeSimulationService.SimulatedCharge withoutPayment = installmentPaidOn(HypotheticalPayment.none());
        NonNegativeMoney price = priceWithMarketingOf(withoutPayment);
        NonNegativeMoney scholarshipSaving = price.minusNotBelowZero(((InvoiceIssuingSimulation.InvoiceWouldBeIssued) withoutPayment.simulation()).total());

        EarlyPaymentSimulation early = installmentPaidOn(HypotheticalPayment.on(date(2026, 4, 1))).earlyPayment();

        assertThat(early.applies()).isTrue();
        assertThat(early.appliedDiscount()).isEqualTo(scholarshipSaving);
        assertThat(early.credit()).isEqualTo(price.times(Percentage.ofPoints(new BigDecimal("50"))).minusNotBelowZero(scholarshipSaving));
    }
}

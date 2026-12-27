package com.red_escuela.backend.billing.service;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.billing.dto.CreateAdHocInvoiceRequest;
import com.red_escuela.backend.billing.entity.PaymentPlanCadence;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingSimulation;
import com.red_escuela.backend.billing.run.service.CreateAdHocInvoiceForProgramEnrollmentTransaction;
import com.red_escuela.backend.billing.simulation.domain.HypotheticalPayment;
import com.red_escuela.backend.billing.simulation.service.FeeSimulationService;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.CurrencyMismatchException;
import com.red_escuela.backend.shared.domain.Money;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static com.red_escuela.backend.shared.domain.TestMoney.ars;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("D-009")
class ProgramBillingEngineCharacterizationIT extends AbstractInvoiceSequenceTest {

    private static final YearMonth APRIL = YearMonth.of(2026, 4);
    private static final LocalDate TODAY = date(2026, 4, 20);

    @Autowired private MonthlyInstallmentRowProcessor rowProcessor;
    @Autowired private FeeSimulationService simulationService;
    @Autowired private CreateAdHocInvoiceForProgramEnrollmentTransaction adHocTransaction;

    private Long enrolledInApril(boolean withCohort) {
        Career career = newCareer();
        Year y26 = newYear(career, 2026, 10, 1, 2, null);
        Long cohort = withCohort ? newCohort(y26, CohortIntake.FIRST, date(2026, 3, 1)) : null;
        today(TODAY);
        return newEnrollment(career, cohort, PaymentPlanCadence.MONTHLY, APRIL, TODAY);
    }

    private Long enrollmentColumn(String column, Long enrollmentId) {
        return jdbcTemplate.queryForObject("select " + column + " from program_enrollment where id = ?", Long.class, enrollmentId);
    }

    @Test
    void theMonthlyRunBillsTheInstallmentOfTheEnrollmentWithItsPriceDueDateAndOwner() {
        Long enrollment = enrolledInApril(true);

        job.run(APRIL);

        List<Invoice> installments = invoices(enrollment, FeeType.MONTHLY_INSTALLMENT);
        assertThat(installments).hasSize(1);
        Invoice installment = installments.get(0);
        assertThat(installment.getPeriod()).isEqualTo(APRIL);
        assertThat(amountDue(installment)).isEqualTo(ars(10000));
        assertThat(installment.getDueDate()).isEqualTo(date(2026, 4, 30));
        assertThat(jdbcTemplate.queryForObject("select a.student_id from invoice i join student_current_account a on a.id = i.student_current_account_id where i.id = ?", Long.class, installment.getId()))
                .isEqualTo(enrollmentColumn("student_id", enrollment));
        assertThat(jdbcTemplate.queryForObject("select program_enrollment_id from invoice_line where invoice_id = ?", Long.class, installment.getId()))
                .isEqualTo(enrollment);
    }

    @Test
    void theMonthlyRunIsIdempotentForTheSameMonth() {
        Long enrollment = enrolledInApril(true);

        job.run(APRIL);
        job.run(APRIL);

        assertThat(invoices(enrollment, FeeType.MONTHLY_INSTALLMENT)).hasSize(1);
    }

    @Test
    void anEnrollmentWithoutCohortIsBilledFromItsEnrollmentDateMonth() {
        Long enrollment = enrolledInApril(false);

        job.run(APRIL);

        assertThat(periods(enrollment, FeeType.MONTHLY_INSTALLMENT)).containsExactly(APRIL);
    }

    @Test
    void aWithdrawnEnrollmentIsNotBilled() {
        Long enrollment = enrolledInApril(true);
        setStatus(enrollment, ProgramEnrollmentStatus.WITHDRAWN);

        job.run(APRIL);

        assertThat(invoices(enrollment, FeeType.MONTHLY_INSTALLMENT)).isEmpty();
    }

    @Test
    void thePreviewListsTheChargesWithAmountAndDueDateWithoutIssuingAnything() {
        Long enrollment = enrolledInApril(true);

        MonthlyInstallmentRowProcessor.MonthlyIssuancePreview preview = rowProcessor.previewProgramEnrollmentIssuance(enrollment, APRIL, TODAY, TODAY);

        assertThat(preview.wouldBeIssued()).extracting(MonthlyInstallmentRowProcessor.PreviewedCharge::kind).containsExactly(FeeType.MONTHLY_INSTALLMENT);
        MonthlyInstallmentRowProcessor.PreviewedCharge charge = preview.wouldBeIssued().get(0);
        assertThat(charge.total().value()).isEqualTo(ars(10000));
        assertThat(charge.dueDate()).isEqualTo(date(2026, 4, 30));
        assertThat(preview.alreadyIssuedInvoiceIds()).isEmpty();
        assertThat(invoices(enrollment, FeeType.MONTHLY_INSTALLMENT)).isEmpty();
    }

    @Test
    void thePreviewAfterTheRunPlansNothingMoreForTheMonth() {
        Long enrollment = enrolledInApril(true);
        job.run(APRIL);

        MonthlyInstallmentRowProcessor.MonthlyIssuancePreview preview = rowProcessor.previewProgramEnrollmentIssuance(enrollment, APRIL, TODAY, TODAY);

        assertThat(preview.wouldBeIssued()).isEmpty();
        assertThat(preview.alreadyIssuedInvoiceIds()).isEmpty();
        assertThat(invoices(enrollment, FeeType.MONTHLY_INSTALLMENT)).hasSize(1);
    }

    @Test
    void theSimulationOfTheMonthReportsItsDueDateAndVerdictWithoutPersistingAnything() {
        Long enrollment = enrolledInApril(true);

        FeeSimulationService.FeeSimulation simulation = simulationService.simulateProgramEnrollmentMonth(enrollment, APRIL, HypotheticalPayment.none());

        assertThat(simulation.charges()).extracting(FeeSimulationService.SimulatedCharge::feeType).containsExactly(FeeType.MONTHLY_INSTALLMENT);
        assertThat(simulation.charges().get(0).dueDate()).isEqualTo(date(2026, 4, 13));
        assertThat(simulation.charges().get(0).simulation()).isInstanceOf(InvoiceIssuingSimulation.InvoiceWouldBeRejected.class);
        assertThat(invoices(enrollment, FeeType.MONTHLY_INSTALLMENT)).isEmpty();
    }

    @Test
    void anAdHocChargeIsIssuedInTheCurrencyOfTheProgramForTheEnrollmentStudent() {
        Long enrollment = enrolledInApril(true);

        var view = transactionTemplate.execute(status -> adHocTransaction.create(enrollment,
                new CreateAdHocInvoiceRequest(FeeType.ADMINISTRATIVE_FEE, ars(1234), date(2026, 5, 15), "Trámite", null, null), "key-1"));

        assertThat(view).isNotNull();
        Invoice adHoc = invoices(enrollment, FeeType.ADMINISTRATIVE_FEE).get(0);
        assertThat(amountDue(adHoc)).isEqualTo(ars(1234));
        assertThat(adHoc.getDueDate()).isEqualTo(date(2026, 5, 15));
        assertThat(jdbcTemplate.queryForObject("select a.student_id from invoice i join student_current_account a on a.id = i.student_current_account_id where i.id = ?", Long.class, adHoc.getId()))
                .isEqualTo(enrollmentColumn("student_id", enrollment));
        assertThat(jdbcTemplate.queryForObject("select program_enrollment_id from invoice_line where invoice_id = ?", Long.class, adHoc.getId()))
                .isEqualTo(enrollment);
    }

    @Test
    void anAdHocChargeInAnotherCurrencyThanTheProgramIsRejectedAndNothingIsIssued() {
        Long enrollment = enrolledInApril(true);

        assertThatThrownBy(() -> transactionTemplate.execute(status -> adHocTransaction.create(enrollment,
                new CreateAdHocInvoiceRequest(FeeType.ADMINISTRATIVE_FEE, Money.of(new BigDecimal("10.00"), Currency.USD), date(2026, 5, 15), "Trámite", null, null), "key-2")))
                .isInstanceOf(CurrencyMismatchException.class);

        assertThat(invoices(enrollment, FeeType.ADMINISTRATIVE_FEE)).isEmpty();
    }
}

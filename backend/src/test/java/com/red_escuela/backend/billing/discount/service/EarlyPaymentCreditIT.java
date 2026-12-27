package com.red_escuela.backend.billing.discount.service;

import com.red_escuela.backend.billing.collections.service.AbstractLateFeeScenarioIT;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinition;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionDraft;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionStatus;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionType;
import com.red_escuela.backend.billing.discount.repository.DiscountDefinitionRepository;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoiceIssuingReason;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.billing.support.BillingTestFixtures;
import com.red_escuela.backend.billing.account.domain.CurrentAccountEntry;
import com.red_escuela.backend.billing.account.service.InvoiceSettlementQueryService;
import com.red_escuela.backend.shared.domain.MonetaryAdjustment;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.time.MutableClock;
import com.red_escuela.backend.testsupport.SlowTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static com.red_escuela.backend.shared.domain.TestMoney.ars;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-577")
@SlowTest(reason = "Each scenario seeds an invoice, pays it and runs the real payment event listener and credit note operation against Postgres")
class EarlyPaymentCreditIT extends AbstractLateFeeScenarioIT {

    private static final int LIMIT_DAY = 10;

    @Autowired
    private DiscountDefinitionRepository definitionRepository;
    @Autowired
    private EarlyPaymentCreditGranter granter;
    @Autowired
    private InvoiceSettlementQueryService settlementQuery;

    @AfterEach
    void cleanUp() {
        MutableClock.INSTANCE.reset();
        jdbc.update("delete from early_payment_credit_grant");
        transactionTemplate.executeWithoutResult(status -> definitionRepository
                .findByDiscountTypeAndStatusOrderByIdAsc(DiscountDefinitionType.EARLY_PAYMENT, DiscountDefinitionStatus.ACTIVE).forEach(this::close));
    }

    private void close(DiscountDefinition definition) {
        definition.closeDiscountDefinition("cleanup", ACTOR, Instant.now());
        definitionRepository.save(definition);
    }

    private void publishEarlyPayment(int year, String points) {
        publishEarlyPayment(year, points, null);
    }

    private void publishEarlyPayment(int year, String points, Money capPerInvoice) {
        publishEarlyPayment(year, points, capPerInvoice, LIMIT_DAY);
    }

    private void publishEarlyPayment(int year, String points, Money capPerInvoice, int limitDay) {
        DiscountDefinitionDraft draft = new DiscountDefinitionDraft("Pronto pago " + year + " " + points, DiscountDefinitionType.EARLY_PAYMENT, InvoiceType.MONTHLY_INSTALLMENT,
                new MonetaryAdjustment.Proportional(Percentage.ofPoints(new BigDecimal(points))), null, d(year, 1, 1), null, 1, capPerInvoice, null, null, null, null, null, null,
                limitDay);
        definitionRepository.save(DiscountDefinition.publishDiscountDefinition(draft, person.getId(), Instant.now()));
    }

    private Invoice marchInstallmentWithScholarship(int year, String scholarship) {
        BillingTestFixtures.InvoiceFixture fixture = BillingTestFixtures.invoice().forCourseEnrollment(enrollment).forPeriod(YearMonth.of(year, 3)).dueOn(d(year, 3, 20))
                .withBaseAmount(price());
        boolean hasScholarship = new BigDecimal(scholarship).signum() > 0;
        return (hasScholarship ? fixture.withScholarshipOf(ars(scholarship)) : fixture).build();
    }

    private void payOn(Invoice invoice, LocalDate paymentDate) {
        MutableClock.INSTANCE.setDate(paymentDate);
        payInFull(invoice, paymentDate, paymentDate);
        awaitEventsDrained();
    }

    private List<Map<String, Object>> earlyPaymentNotesOf(Invoice invoice) {
        return jdbc.queryForList("select * from credit_note where invoice_id = ? and reason = 'EARLY_PAYMENT_DISCOUNT'", invoice.getId());
    }

    private List<Map<String, Object>> grantsOf(Invoice invoice) {
        return jdbc.queryForList("select * from early_payment_credit_grant where invoice_id = ?", invoice.getId());
    }

    @Test
    void givenNoDiscountApplied_whenPaidOnTheLimitDay_thenTheWholeEarlyPaymentSavingIsCredited() {
        arrange(2501);
        publishEarlyPayment(2501, "10");
        Invoice invoice = marchInstallmentWithScholarship(2501, "0.00");

        payOn(invoice, d(2501, 3, LIMIT_DAY));

        assertThat(earlyPaymentNotesOf(invoice)).hasSize(1);
        assertThat((BigDecimal) earlyPaymentNotesOf(invoice).get(0).get("total_amount")).isEqualByComparingTo("10000.00");
        assertThat(grantsOf(invoice)).hasSize(1);
        assertThat((BigDecimal) grantsOf(invoice).get(0).get("credit_amount")).isEqualByComparingTo("10000.00");
        assertThat((BigDecimal) grantsOf(invoice).get(0).get("applied_discount")).isEqualByComparingTo("0.00");
    }

    @Test
    void givenAnInstallmentIssuedInUpfrontMode_whenPaidOnTime_thenNothingIsCredited() {
        arrange(2530);
        publishEarlyPayment(2530, "10");
        Invoice invoice = BillingTestFixtures.invoice().forCourseEnrollment(enrollment).forPeriod(YearMonth.of(2530, 3)).dueOn(d(2530, 3, 20)).withBaseAmount(price())
                .issuedFor(InvoiceIssuingReason.COURSE_UPFRONT_RUN).build();

        payOn(invoice, d(2530, 3, LIMIT_DAY));

        assertThat(earlyPaymentNotesOf(invoice)).isEmpty();
        assertThat(grantsOf(invoice)).isEmpty();
    }

    @Test
    void givenALimitDayAfterTheDueDate_whenPaidAfterTheDueDate_thenNothingIsCredited() {
        arrange(2520);
        publishEarlyPayment(2520, "10", null, 28);
        Invoice invoice = marchInstallmentWithScholarship(2520, "0.00");

        payOn(invoice, d(2520, 3, 25));

        assertThat(earlyPaymentNotesOf(invoice)).isEmpty();
        assertThat(grantsOf(invoice)).isEmpty();
    }

    @Test
    void givenALimitDayAfterTheDueDate_whenPaidOnTheDueDate_thenTheCreditIsEmitted() {
        arrange(2521);
        publishEarlyPayment(2521, "10", null, 28);
        Invoice invoice = marchInstallmentWithScholarship(2521, "0.00");

        payOn(invoice, d(2521, 3, 20));

        assertThat(earlyPaymentNotesOf(invoice)).hasSize(1);
    }

    @Test
    void givenAScholarshipThatSavesLess_whenPaidOnTime_thenOnlyTheDifferenceIsCredited() {
        arrange(2502);
        publishEarlyPayment(2502, "10");
        Invoice invoice = marchInstallmentWithScholarship(2502, "4000.00");

        payOn(invoice, d(2502, 3, 5));

        assertThat(earlyPaymentNotesOf(invoice)).hasSize(1);
        assertThat((BigDecimal) earlyPaymentNotesOf(invoice).get(0).get("total_amount")).isEqualByComparingTo("6000.00");
        assertThat((BigDecimal) grantsOf(invoice).get(0).get("early_payment_saving")).isEqualByComparingTo("10000.00");
        assertThat((BigDecimal) grantsOf(invoice).get(0).get("applied_discount")).isEqualByComparingTo("4000.00");
    }

    @Test
    void givenAScholarshipThatSavesTheSame_whenPaidOnTime_thenNothingIsCredited() {
        arrange(2503);
        publishEarlyPayment(2503, "10");
        Invoice invoice = marchInstallmentWithScholarship(2503, "10000.00");

        payOn(invoice, d(2503, 3, 5));

        assertThat(earlyPaymentNotesOf(invoice)).isEmpty();
        assertThat(grantsOf(invoice)).isEmpty();
    }

    @Test
    void givenAScholarshipThatSavesMore_whenPaidOnTime_thenNothingIsCredited() {
        arrange(2504);
        publishEarlyPayment(2504, "10");
        Invoice invoice = marchInstallmentWithScholarship(2504, "12000.00");

        payOn(invoice, d(2504, 3, 5));

        assertThat(earlyPaymentNotesOf(invoice)).isEmpty();
        assertThat(grantsOf(invoice)).isEmpty();
    }

    @Test
    void givenNoDiscountApplied_whenPaidTheDayAfterTheLimitDay_thenNothingIsCredited() {
        arrange(2505);
        publishEarlyPayment(2505, "10");
        Invoice invoice = marchInstallmentWithScholarship(2505, "0.00");

        payOn(invoice, d(2505, 3, LIMIT_DAY + 1));

        assertThat(earlyPaymentNotesOf(invoice)).isEmpty();
        assertThat(grantsOf(invoice)).isEmpty();
    }

    @Test
    void givenNoEarlyPaymentRule_whenPaidOnTime_thenNothingIsCredited() {
        arrange(2506);
        Invoice invoice = marchInstallmentWithScholarship(2506, "0.00");

        payOn(invoice, d(2506, 3, 5));

        assertThat(earlyPaymentNotesOf(invoice)).isEmpty();
    }
    @Test
    void givenTheCreditWasGrantedAndThePaymentWasReversed_whenPaidAgain_thenTheRowIsNotCreditedTwice() {
        arrange(2507);
        publishEarlyPayment(2507, "10");
        Invoice invoice = marchInstallmentWithScholarship(2507, "0.00");
        MutableClock.INSTANCE.setDate(d(2507, 3, 5));
        CurrentAccountEntry credit = payInFull(invoice, d(2507, 3, 5), d(2507, 3, 5));
        awaitEventsDrained();

        reversePayment(invoice, credit, d(2507, 3, 6), 0);
        awaitEventsDrained();
        MutableClock.INSTANCE.setDate(d(2507, 3, 7));
        payInFull(invoice, d(2507, 3, 7), d(2507, 3, 7));
        awaitEventsDrained();

        assertThat(earlyPaymentNotesOf(invoice)).hasSize(1);
        assertThat(grantsOf(invoice)).hasSize(1);
    }

    @Test
    void givenTheCreditWasGranted_whenTheSameSettlementIsProcessedAgain_thenNothingIsCreditedAgain() {
        arrange(2508);
        publishEarlyPayment(2508, "10");
        Invoice invoice = marchInstallmentWithScholarship(2508, "0.00");
        payOn(invoice, d(2508, 3, 5));

        int grantedAgain = transactionTemplate.execute(status -> granter.grantCreditsOfSettledInvoice(invoice.getId(),
                settlementQuery.findCurrentSettlementOfInvoice(invoice.getId()).orElseThrow()));

        assertThat(grantedAgain).isZero();
        assertThat(earlyPaymentNotesOf(invoice)).hasSize(1);
    }

    @Test
    void givenTwoActiveRules_whenPaidOnTime_thenTheOneWithTheBiggestSavingIsCredited() {
        arrange(2509);
        publishEarlyPayment(2509, "10");
        publishEarlyPayment(2509, "15");
        Invoice invoice = marchInstallmentWithScholarship(2509, "0.00");

        payOn(invoice, d(2509, 3, 5));

        assertThat(earlyPaymentNotesOf(invoice)).hasSize(1);
        assertThat((BigDecimal) earlyPaymentNotesOf(invoice).get(0).get("total_amount")).isEqualByComparingTo("15000.00");
    }

    @Test
    void givenACapPerInvoice_whenPaidOnTime_thenTheCreditIsComputedOnTheCappedSaving() {
        arrange(2510);
        publishEarlyPayment(2510, "10", ars("3000.00"));
        Invoice invoice = marchInstallmentWithScholarship(2510, "1000.00");

        payOn(invoice, d(2510, 3, 5));

        assertThat((BigDecimal) earlyPaymentNotesOf(invoice).get(0).get("total_amount")).isEqualByComparingTo("2000.00");
        assertThat((BigDecimal) grantsOf(invoice).get(0).get("early_payment_saving")).isEqualByComparingTo("3000.00");
    }
}

package com.red_escuela.backend.billing.discount.operation;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.billing.discount.domain.EnrollmentReference;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.billing.invoice.operation.IssuingScenarioFactory;
import com.red_escuela.backend.billing.note.domain.CreditNoteReason;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.module.AppliedDiscountQuery;
import com.red_escuela.backend.shared.module.AppliedDiscountReadPort;
import com.red_escuela.backend.shared.module.AppliedDiscountSummary;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class AppliedDiscountReadPortIT extends AbstractStudentDiscountIssuingIT {

    private static final YearMonth MARCH = YearMonth.of(2027, 3);
    private static final AppliedDiscountQuery YEAR_2027 = new AppliedDiscountQuery(LocalDate.of(2027, 1, 1),
            LocalDate.of(2027, 12, 31), Currency.ARS);

    @Autowired private AppliedDiscountReadPort port;

    private static Money ars(String amount) {
        return Money.of(new BigDecimal(amount), Currency.ARS);
    }

    private AppliedDiscountSummary summary() {
        return port.summarizeAppliedDiscounts(YEAR_2027);
    }

    private IssuingScenarioFactory.Learner learnerWithScholarship(String points) {
        IssuingScenarioFactory.Learner another = newPlainLearner();
        factory.grantScholarship(offering, another, Percentage.ofPoints(new BigDecimal(points)), MARCH, MARCH);
        return another;
    }

    private void issueInstallmentOf(IssuingScenarioFactory.Learner target) {
        today(MARCH.atDay(1));
        issue(installmentOf(target, MARCH));
    }

    @Test
    void scholarshipDiscountCountsOnItsLineAndInTheTotalOverTheGrossInstallment() {
        AppliedDiscountSummary before = summary();

        issueInstallmentOf(learnerWithScholarship("10"));

        AppliedDiscountSummary after = summary();
        assertThat(after.grossInstallments().minus(before.grossInstallments())).isEqualTo(ars("80000.00"));
        assertThat(after.scholarships().minus(before.scholarships())).isEqualTo(ars("8000.00"));
        assertThat(after.campaigns()).isEqualTo(before.campaigns());
        assertThat(after.individualOffers()).isEqualTo(before.individualOffers());
        assertThat(after.automatic()).isEqualTo(before.automatic());
    }

    @Test
    void cohortPromotionCountsAsCampaign() {
        AppliedDiscountSummary before = summary();
        IssuingScenarioFactory.Learner promoted = newPlainLearner();
        factory.acquireCohortPromotion(offering, promoted, FeeType.MONTHLY_INSTALLMENT, Percentage.ofPoints(new BigDecimal("20")), 3);

        issueInstallmentOf(promoted);

        AppliedDiscountSummary after = summary();
        assertThat(after.campaigns().minus(before.campaigns())).isEqualTo(ars("16000.00"));
        assertThat(after.scholarships()).isEqualTo(before.scholarships());
    }

    @Test
    void individualDiscountCountsAsIndividualOffer() {
        AppliedDiscountSummary before = summary();
        IssuingScenarioFactory.Learner discounted = newPlainLearner();
        grantAsDirectorTo(EnrollmentReference.ofProgram(discounted.programEnrollmentId()),
                individual(InvoiceType.MONTHLY_INSTALLMENT, percent("5"), MARCH, MARCH, "Hermano"));

        issueInstallmentOf(discounted);

        AppliedDiscountSummary after = summary();
        assertThat(after.individualOffers().minus(before.individualOffers())).isEqualTo(ars("4000.00"));
    }

    @Test
    void annualUpfrontDiscountCountsOnlyAsAutomaticAndInTheTotal() {
        AppliedDiscountSummary before = summary();
        IssuingScenarioFactory.Learner annual = learnerWithScholarship("10");
        issueInstallmentOf(annual);
        reclassifyDiscountsOfLearnerAsAnnualUpfront(annual);

        AppliedDiscountSummary after = summary();

        assertThat(after.automatic().minus(before.automatic())).isEqualTo(ars("8000.00"));
        assertThat(after.scholarships()).isEqualTo(before.scholarships());
        assertThat(after.totalDiscounted().minus(before.totalDiscounted())).isEqualTo(ars("8000.00"));
    }

@Test
void installmentsOutsideThePeriodDoNotCount() {
    AppliedDiscountQuery fromApril = new AppliedDiscountQuery(LocalDate.of(2027, 4, 1), LocalDate.of(2027, 12, 31), Currency.ARS);
    AppliedDiscountSummary before = port.summarizeAppliedDiscounts(fromApril);

    issueInstallmentOf(learnerWithScholarship("10"));

    AppliedDiscountSummary after = port.summarizeAppliedDiscounts(fromApril);
    assertThat(after.grossInstallments()).isEqualTo(before.grossInstallments());
    assertThat(after.scholarships()).isEqualTo(before.scholarships());
}

    @Test
    void cancelledInstallmentReleasesItsGrossAndItsDiscount() {
        AppliedDiscountSummary before = summary();
        IssuingScenarioFactory.Learner cancelled = learnerWithScholarship("10");
        today(MARCH.atDay(1));
        Long invoiceId = issue(installmentOf(cancelled, MARCH));

        cancelAsDirector(invoiceId, CreditNoteReason.BILLING_ERROR);

        AppliedDiscountSummary after = summary();
        assertThat(after.grossInstallments()).isEqualTo(before.grossInstallments());
        assertThat(after.scholarships()).isEqualTo(before.scholarships());
    }

@Test
void otherCurrencyIsNotMixedIn() {
    AppliedDiscountQuery usdQuery = new AppliedDiscountQuery(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31), Currency.USD);
    AppliedDiscountSummary before = port.summarizeAppliedDiscounts(usdQuery);

    issueInstallmentOf(learnerWithScholarship("10"));

    AppliedDiscountSummary after = port.summarizeAppliedDiscounts(usdQuery);
    assertThat(after.grossInstallments()).isEqualTo(before.grossInstallments());
    assertThat(after.grossInstallments().currency()).isEqualTo(Currency.USD);
}

    private void reclassifyDiscountsOfLearnerAsAnnualUpfront(IssuingScenarioFactory.Learner target) {
        jdbc.execute("alter table invoice_discount disable trigger trg_invoice_discount_immutable_when_issued");
        try {
            jdbc.update("update invoice_discount set discount_type = 'ANNUAL_UPFRONT' where invoice_line_id in "
                    + "(select id from invoice_line where program_enrollment_id = ?)", target.programEnrollmentId());
        } finally {
            jdbc.execute("alter table invoice_discount enable trigger trg_invoice_discount_immutable_when_issued");
        }
    }
}

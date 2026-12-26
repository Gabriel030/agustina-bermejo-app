package com.red_escuela.backend.billing.discount.domain;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.MonetaryAdjustment;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.domain.Percentage;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-577")
class EarlyPaymentCreditTest {

    private static NonNegativeMoney ars(String amount) {
        return NonNegativeMoney.of(new BigDecimal(amount), Currency.ARS);
    }

    private static MonetaryAdjustment percent(String points) {
        return new MonetaryAdjustment.Proportional(Percentage.ofPoints(new BigDecimal(points)));
    }

    @Test
    void whenNoDiscountWasApplied_thenTheCreditIsTheWholeEarlyPaymentSaving() {
        NonNegativeMoney credit = EarlyPaymentCredit.over(percent("10"), Optional.empty(), ars("50000.00"), ars("0.00"));

        assertThat(credit).isEqualTo(ars("5000.00"));
    }

    @Test
    void whenEarlyPaymentSavesMoreThanTheAppliedDiscount_thenTheCreditIsOnlyTheDifference() {
        NonNegativeMoney credit = EarlyPaymentCredit.over(percent("10"), Optional.empty(), ars("50000.00"), ars("2000.00"));

        assertThat(credit).isEqualTo(ars("3000.00"));
    }

    @Test
    void whenTheAppliedDiscountSavesMoreThanEarlyPayment_thenNothingIsCredited() {
        NonNegativeMoney credit = EarlyPaymentCredit.over(percent("10"), Optional.empty(), ars("50000.00"), ars("7000.00"));

        assertThat(credit).isEqualTo(ars("0.00"));
    }

    @Test
    void whenBothSaveTheSame_thenNothingIsCredited() {
        NonNegativeMoney credit = EarlyPaymentCredit.over(percent("10"), Optional.empty(), ars("50000.00"), ars("5000.00"));

        assertThat(credit).isEqualTo(ars("0.00"));
    }

    @Test
    void whenTheCapCutsTheEarlyPaymentSaving_thenTheCreditIsComputedOnTheCappedSaving() {
        NonNegativeMoney credit = EarlyPaymentCredit.over(percent("20"), Optional.of(ars("4000.00")), ars("50000.00"), ars("1000.00"));

        assertThat(credit).isEqualTo(ars("3000.00"));
    }
}

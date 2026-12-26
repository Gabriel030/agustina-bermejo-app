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
class EarlyPaymentQuoteTest {

    private static NonNegativeMoney ars(String amount) {
        return NonNegativeMoney.of(new BigDecimal(amount), Currency.ARS);
    }

    private static MonetaryAdjustment percent(String points) {
        return new MonetaryAdjustment.Proportional(Percentage.ofPoints(new BigDecimal(points)));
    }

    private static Optional<EarlyPaymentQuote> quote(String points, Optional<NonNegativeMoney> cap, String lineAmount, String appliedDiscount) {
        return EarlyPaymentQuote.of(5L, percent(points), cap, ars(lineAmount), ars(appliedDiscount));
    }

    @Test
    void whenNoDiscountWasApplied_thenTheCreditIsTheWholeEarlyPaymentSaving() {
        Optional<EarlyPaymentQuote> quote = quote("10", Optional.empty(), "50000.00", "0.00");

        assertThat(quote).get().extracting(EarlyPaymentQuote::credit).isEqualTo(ars("5000.00"));
    }

    @Test
    void whenEarlyPaymentSavesMoreThanTheAppliedDiscount_thenTheCreditIsOnlyTheDifference() {
        Optional<EarlyPaymentQuote> quote = quote("10", Optional.empty(), "50000.00", "2000.00");

        assertThat(quote).get().extracting(EarlyPaymentQuote::credit).isEqualTo(ars("3000.00"));
        assertThat(quote).get().extracting(EarlyPaymentQuote::saving).isEqualTo(ars("5000.00"));
        assertThat(quote).get().extracting(EarlyPaymentQuote::appliedDiscount).isEqualTo(ars("2000.00"));
    }

    @Test
    void whenTheAppliedDiscountSavesMoreThanEarlyPayment_thenThereIsNoQuote() {
        assertThat(quote("10", Optional.empty(), "50000.00", "7000.00")).isEmpty();
    }

    @Test
    void whenBothSaveTheSame_thenThereIsNoQuote() {
        assertThat(quote("10", Optional.empty(), "50000.00", "5000.00")).isEmpty();
    }

    @Test
    void whenTheCapCutsTheEarlyPaymentSaving_thenTheCreditIsComputedOnTheCappedSaving() {
        Optional<EarlyPaymentQuote> quote = quote("20", Optional.of(ars("4000.00")), "50000.00", "1000.00");

        assertThat(quote).get().extracting(EarlyPaymentQuote::credit).isEqualTo(ars("3000.00"));
    }

    @Test
    void whenTheCreditExceedsWhatIsCreditable_thenItIsCappedToTheCreditable() {
        EarlyPaymentQuote quote = quote("10", Optional.empty(), "50000.00", "0.00").orElseThrow();

        assertThat(quote.cappedTo(ars("1200.00")).credit()).isEqualTo(ars("1200.00"));
        assertThat(quote.cappedTo(ars("9000.00")).credit()).isEqualTo(ars("5000.00"));
    }
}

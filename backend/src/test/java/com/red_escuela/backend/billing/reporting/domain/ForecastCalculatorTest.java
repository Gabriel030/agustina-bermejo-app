package com.red_escuela.backend.billing.reporting.domain;

import org.junit.jupiter.api.Tag;
import com.red_escuela.backend.shared.domain.CurrencyMismatchException;
import com.red_escuela.backend.shared.domain.InvalidPercentageException;
import com.red_escuela.backend.shared.domain.NegativeMoneyAmountException;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.domain.SignedPercentage;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static com.red_escuela.backend.billing.reporting.domain.ForecastTestData.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("D-565")
@Tag("D-568")
@Tag("D-569")
class ForecastCalculatorTest {

    private static final YearMonth JAN = YearMonth.of(2027, 1);
    private static final YearMonth FEB = YearMonth.of(2027, 2);
    private static final YearMonth MAR = YearMonth.of(2027, 3);

    private final ForecastCalculator calculator = new ForecastCalculator();

    @Test
    void emptyInputYieldsZerosInEveryLayer() {
        ForecastResult result = calculator.calculateForecast(input(ceiling(), 3, List.of()));

        assertThat(result.months()).containsExactly(FROM, JAN, FEB);
        assertThat(result.total()).isEqualTo(ars("0"));
        assertThat(sumOf(result.paid())).isEqualTo(ars("0"));
        assertThat(sumOf(result.issued())).isEqualTo(ars("0"));
        assertThat(sumOf(result.projected())).isEqualTo(ars("0"));
        assertThat(result.byOffer()).isEmpty();
        assertThat(result.possibles()).isEmpty();
        assertThat(result.paid()).hasSize(3);
    }

    @Test
    void zeroMoraAndZeroDropIsTheCeilingAndLeavesProjectedUntouched() {
        ForecastResult result = calculator.calculateForecast(input(ceiling(), 3, List.of(charge(PROGRAMMING, JAN, "1000.55"), charge(PROGRAMMING, FEB, "1000.55"))));

        assertThat(result.ceiling()).isTrue();
        assertThat(amountOf(result.projected(), JAN)).isEqualTo(ars("1000.55"));
        assertThat(amountOf(result.projected(), FEB)).isEqualTo(ars("1000.55"));
    }

    @Test
    void anyAssumptionOtherThanZeroIsNotTheCeiling() {
        assertThat(calculator.calculateForecast(input(assumptions("0.01", "0", true), 2, List.of())).ceiling()).isFalse();
        assertThat(calculator.calculateForecast(input(assumptions("0", "0.01", true), 2, List.of())).ceiling()).isFalse();
    }

    @Test
    void moraOfOneHundredPercentZeroesProjectedButNotPaidNorIssued() {
        ForecastResult result = calculator.calculateForecast(inputWith(assumptions("100", "0", true), 2,
                List.of(new ForecastPaidFact(FROM, ars("500"))), List.of(new ForecastIssuedFact(LocalDate.of(2026, 12, 28), ars("300"))),
                List.of(charge(PROGRAMMING, JAN, "1000")), List.of()));

        assertThat(sumOf(result.projected())).isEqualTo(ars("0"));
        assertThat(amountOf(result.paid(), FROM)).isEqualTo(ars("500"));
        assertThat(amountOf(result.issued(), FROM)).isEqualTo(ars("300"));
    }

    @Test
    void dropOfOneHundredPercentKeepsOnlyTheFirstMonthOfTheHorizon() {
        ForecastResult result = calculator.calculateForecast(input(assumptions("0", "100", true), 3,
                List.of(charge(PROGRAMMING, FROM, "1000"), charge(PROGRAMMING, JAN, "1000"), charge(PROGRAMMING, FEB, "1000"))));

        assertThat(amountOf(result.projected(), FROM)).isEqualTo(ars("1000"));
        assertThat(amountOf(result.projected(), JAN)).isEqualTo(ars("0"));
        assertThat(amountOf(result.projected(), FEB)).isEqualTo(ars("0"));
    }

    @Test
    void dropCompoundsMonthByMonthAndMoraAppliesOnce() {
        ForecastResult result = calculator.calculateForecast(input(assumptions("10", "5", true), 3,
                List.of(charge(PROGRAMMING, FROM, "1000"), charge(PROGRAMMING, JAN, "1000"), charge(PROGRAMMING, FEB, "1000"))));

        assertThat(amountOf(result.projected(), FROM)).isEqualTo(ars("900.00"));
        assertThat(amountOf(result.projected(), JAN)).isEqualTo(ars("855.00"));
        assertThat(amountOf(result.projected(), FEB)).isEqualTo(ars("812.25"));
    }

    @Test
    void assumptionsRoundDownPerChargeNeverOverestimating() {
        ForecastResult result = calculator.calculateForecast(input(assumptions("33.33", "0", true), 2,
                List.of(charge(PROGRAMMING, FROM, "10.09"), charge(PROGRAMMING, FROM, "10.09"))));

        assertThat(amountOf(result.projected(), FROM)).isEqualTo(ars("13.44"));
    }

    @Test
    void assumptionsNeverTouchPaidNorIssuedLayers() {
        List<ForecastPaidFact> paid = List.of(new ForecastPaidFact(FROM, ars("777.77")));
        List<ForecastIssuedFact> issued = List.of(new ForecastIssuedFact(LocalDate.of(2027, 1, 10), ars("333.33")));

        ForecastResult result = calculator.calculateForecast(inputWith(assumptions("50", "50", true), 3, paid, issued, List.of(charge(PROGRAMMING, FEB, "100")), List.of()));

        assertThat(amountOf(result.paid(), FROM)).isEqualTo(ars("777.77"));
        assertThat(amountOf(result.issued(), JAN)).isEqualTo(ars("333.33"));
    }

    @Test
    void paidOfMonthsNotYetStartedIsIgnored() {
        ForecastResult result = calculator.calculateForecast(inputWith(ceiling(), 3, List.of(new ForecastPaidFact(FROM, ars("100")), new ForecastPaidFact(JAN, ars("999"))),
                List.of(), List.of(), List.of()));

        assertThat(sumOf(result.paid())).isEqualTo(ars("100"));
    }

    @Test
    void issuedNotYetDueIsImputedToTheMonthOfItsDueDate() {
        ForecastResult result = calculator.calculateForecast(inputWith(ceiling(), 3, List.of(), List.of(new ForecastIssuedFact(LocalDate.of(2027, 2, 10), ars("400"))),
                List.of(), List.of()));

        assertThat(amountOf(result.issued(), FEB)).isEqualTo(ars("400"));
        assertThat(amountOf(result.issued(), FROM)).isEqualTo(ars("0"));
    }

    @Test
    void issuedDueOnTheCutoffDayIsNotOverdueAndStaysInItsMonth() {
        ForecastResult result = calculator.calculateForecast(inputWith(ceiling(), 3, List.of(), List.of(new ForecastIssuedFact(CUTOFF, ars("400"))), List.of(), List.of()));

        assertThat(amountOf(result.issued(), FROM)).isEqualTo(ars("400"));
    }

    @Test
    void overdueIssuedIsImputedToTheCurrentMonth() {
        ForecastResult result = calculator.calculateForecast(inputWith(ceiling(), 3, List.of(), List.of(new ForecastIssuedFact(LocalDate.of(2026, 9, 10), ars("400")),
                new ForecastIssuedFact(LocalDate.of(2026, 12, 1), ars("100"))), List.of(), List.of()));

        assertThat(amountOf(result.issued(), FROM)).isEqualTo(ars("500"));
    }

    @Test
    void partialMonthIsTheCutoffMonthOnlyWhenInsideTheHorizon() {
        assertThat(calculator.calculateForecast(input(ceiling(), 3, List.of())).partialMonth()).contains(FROM);
        ForecastInput later = new ForecastInput(com.red_escuela.backend.shared.domain.Currency.ARS, JAN, 3, CUTOFF, ceiling(), List.of(), List.of(), List.of(), List.of());
        assertThat(calculator.calculateForecast(later).partialMonth()).isEmpty();
    }

    @Test
    void chargesOutsideTheHorizonAreIgnored() {
        ForecastResult result = calculator.calculateForecast(input(ceiling(), 2, List.of(charge(PROGRAMMING, MAR, "1000"), charge(PROGRAMMING, YearMonth.of(2026, 11), "50"))));

        assertThat(sumOf(result.projected())).isEqualTo(ars("0"));
        assertThat(result.byOffer()).isEmpty();
    }

    @Test
    void scheduledPriceIncreaseOfASingleMonthChangesOnlyThatMonth() {
        ForecastResult result = calculator.calculateForecast(input(ceiling(), 3,
                List.of(charge(PROGRAMMING, FROM, "1000"), charge(PROGRAMMING, JAN, "1200"), charge(PROGRAMMING, FEB, "1000"))));

        assertThat(amountOf(result.projected(), JAN)).isEqualTo(ars("1200"));
        assertThat(amountOf(result.projected(), FEB)).isEqualTo(ars("1000"));
    }

    @Test
    void discountsAlreadyAppliedInTheChargeAmountAreNotAppliedTwice() {
        ForecastResult result = calculator.calculateForecast(input(ceiling(), 1, List.of(charge(PROGRAMMING, FROM, "700"))));

        assertThat(amountOf(result.projected(), FROM)).isEqualTo(ars("700"));
    }

    @Test
    void possiblesNeverAddToAnyTotal() {
        ForecastPossibleFact possible = new ForecastPossibleFact(ForecastPossibleFact.UNPAID_REQUEST, 38, ars("95000"));
        ForecastResult withPossibles = calculator.calculateForecast(inputWith(ceiling(), 2, List.of(), List.of(), List.of(charge(PROGRAMMING, JAN, "100")), List.of(possible)));
        ForecastResult without = calculator.calculateForecast(input(ceiling(), 2, List.of(charge(PROGRAMMING, JAN, "100"))));

        assertThat(withPossibles.total()).isEqualTo(without.total());
        assertThat(withPossibles.projected()).isEqualTo(without.projected());
        assertThat(withPossibles.possibles()).singleElement().satisfies(item -> {
            assertThat(item.people()).isEqualTo(38);
            assertThat(item.total()).isEqualTo(ars("3610000"));
        });
    }

    @Test
    void possiblesOfTheSameStageAndFeeAreGroupedAndOrderedByTotal() {
        List<ForecastPossibleFact> possibles = List.of(
                new ForecastPossibleFact(ForecastPossibleFact.UNPAID_REQUEST, 1, ars("95000")),
                new ForecastPossibleFact(ForecastPossibleFact.UNPAID_REQUEST, 1, ars("120000")),
                new ForecastPossibleFact(ForecastPossibleFact.UNPAID_REQUEST, 1, ars("95000")));

        ForecastResult result = calculator.calculateForecast(inputWith(ceiling(), 2, List.of(), List.of(), List.of(), possibles));

        assertThat(result.possibles()).containsExactly(
                new ForecastPossible(ForecastPossibleFact.UNPAID_REQUEST, 2, ars("95000"), ars("190000")),
                new ForecastPossible(ForecastPossibleFact.UNPAID_REQUEST, 1, ars("120000"), ars("120000")));
    }

    @Test
    void offersAreRankedWithShareAndMonthlySeries() {
        ForecastResult result = calculator.calculateForecast(input(ceiling(), 2, List.of(charge(ENGLISH, JAN, "250"), charge(PROGRAMMING, JAN, "750"))));

        assertThat(result.byOffer()).extracting(ForecastOfferProjection::offer).containsExactly(PROGRAMMING, ENGLISH);
        assertThat(result.byOffer().get(0).share().points()).isEqualByComparingTo(new BigDecimal("75.00"));
        assertThat(result.byOffer().get(1).share().points()).isEqualByComparingTo(new BigDecimal("25.00"));
        assertThat(amountOf(result.byOffer().get(0).monthly(), JAN)).isEqualTo(ars("750"));
    }

    @Test
    void mixedCurrencyInputIsRejected() {
        ForecastInput mixed = inputWith(ceiling(), 2, List.of(new ForecastPaidFact(FROM, usd("10"))), List.of(), List.of(), List.of());

        assertThatThrownBy(() -> calculator.calculateForecast(mixed)).isInstanceOf(CurrencyMismatchException.class);
        assertThatThrownBy(() -> calculator.calculateForecast(inputWith(ceiling(), 2, List.of(), List.of(), List.of(new ForecastCharge(1L, PROGRAMMING, JAN, usd("1"))), List.of())))
                .isInstanceOf(CurrencyMismatchException.class);
        assertThatThrownBy(() -> calculator.calculateForecast(inputWith(ceiling(), 2, List.of(), List.of(new ForecastIssuedFact(CUTOFF, usd("1"))), List.of(), List.of())))
                .isInstanceOf(CurrencyMismatchException.class);
        assertThatThrownBy(() -> calculator.calculateForecast(inputWith(ceiling(), 2, List.of(), List.of(), List.of(),
                List.of(new ForecastPossibleFact(ForecastPossibleFact.UNPAID_REQUEST, 1, usd("1"))))))
                .isInstanceOf(CurrencyMismatchException.class);
    }

    @Test
    void noEnrollmentEndingYieldsEmptyEndings() {
        ForecastResult result = calculator.calculateForecast(input(ceiling(), 3, List.of(chargeOf(1L, PROGRAMMING, FROM, "100"), chargeOf(1L, PROGRAMMING, JAN, "100"),
                chargeOf(1L, PROGRAMMING, FEB, "100"))));

        assertThat(result.endings().people()).isZero();
        assertThat(result.endings().monthlyAmount()).isEqualTo(ars("0"));
        assertThat(result.endings().firstMonth()).isEmpty();
    }

    @Test
    void enrollmentWithoutChargeInTheLastMonthEndsAndItsLastChargeIsWhatStopsBeingCollected() {
        ForecastResult result = calculator.calculateForecast(input(assumptions("10", "0", true), 3, List.of(
                chargeOf(1L, PROGRAMMING, FROM, "100"), chargeOf(1L, PROGRAMMING, JAN, "120"),
                chargeOf(2L, PROGRAMMING, FROM, "100"), chargeOf(2L, PROGRAMMING, JAN, "100"), chargeOf(2L, PROGRAMMING, FEB, "100"))));

        assertThat(result.endings().people()).isEqualTo(1);
        assertThat(result.endings().monthlyAmount()).isEqualTo(ars("120"));
        assertThat(result.endings().firstMonth()).contains(FEB);
    }

    @Test
    void endingsAddUpEveryEnrollmentAndReportTheEarliestFirstMonth() {
        ForecastResult result = calculator.calculateForecast(input(ceiling(), 3, List.of(
                chargeOf(1L, PROGRAMMING, FROM, "100"),
                chargeOf(2L, ENGLISH, FROM, "50"), chargeOf(2L, ENGLISH, JAN, "70"),
                chargeOf(3L, PROGRAMMING, FEB, "10"))));

        assertThat(result.endings().people()).isEqualTo(2);
        assertThat(result.endings().monthlyAmount()).isEqualTo(ars("170"));
        assertThat(result.endings().firstMonth()).contains(JAN);
    }

    @Test
    void increaseMultipliesProjectedChargesFromTheChosenMonthOnly() {
        ForecastAssumptions increase = ceiling().withIncrease(Percentage.ofPoints(new BigDecimal("10")), JAN);

        ForecastResult result = calculator.calculateForecast(input(increase, 3, List.of(charge(PROGRAMMING, FROM, "1000"), charge(PROGRAMMING, JAN, "1000"),
                charge(PROGRAMMING, FEB, "1000"))));

        assertThat(amountOf(result.projected(), FROM)).isEqualTo(ars("1000"));
        assertThat(amountOf(result.projected(), JAN)).isEqualTo(ars("1100"));
        assertThat(amountOf(result.projected(), FEB)).isEqualTo(ars("1100"));
        assertThat(result.assumptions().increaseFrom()).contains(JAN);
    }

    @Test
    void increaseDoesNotTouchPaidNorIssuedLayers() {
        ForecastAssumptions increase = ceiling().withIncrease(Percentage.ofPoints(new BigDecimal("50")), FROM);

        ForecastResult result = calculator.calculateForecast(inputWith(increase, 2, List.of(new ForecastPaidFact(FROM, ars("200"))),
                List.of(new ForecastIssuedFact(LocalDate.of(2027, 1, 10), ars("300"))), List.of(), List.of()));

        assertThat(sumOf(result.paid())).isEqualTo(ars("200"));
        assertThat(sumOf(result.issued())).isEqualTo(ars("300"));
    }

    @Test
    void increaseCombinesWithMoraOnTheSameCharge() {
        ForecastAssumptions combined = assumptions("10", "0", true).withIncrease(Percentage.ofPoints(new BigDecimal("20")), FROM);

        ForecastResult result = calculator.calculateForecast(input(combined, 1, List.of(charge(PROGRAMMING, FROM, "1000"))));

        assertThat(amountOf(result.projected(), FROM)).isEqualTo(ars("1080"));
    }

    @Test
    void yearlyDropLeavesTheGivenShareOfStudentsAtTheEleventhMonth() {
        ForecastAssumptions yearly = ceiling().withYearlyDrop(Percentage.ofPoints(new BigDecimal("40")));
        YearMonth eleventh = FROM.plusMonths(11);

        ForecastResult result = calculator.calculateForecast(input(yearly, 12, List.of(charge(PROGRAMMING, FROM, "1000"), charge(PROGRAMMING, eleventh, "1000"))));

        assertThat(amountOf(result.projected(), FROM)).isEqualTo(ars("1000"));
        assertThat(amountOf(result.projected(), eleventh).amount()).isBetween(new BigDecimal("599.00"), new BigDecimal("600.00"));
        assertThat(result.assumptions().dropPercentYear()).contains(Percentage.ofPoints(new BigDecimal("40")));
        assertThat(result.ceiling()).isFalse();
    }

    @Test
    void yearlyDropOfOneHundredPercentZeroesEveryMonthAfterTheFirst() {
        ForecastAssumptions yearly = ceiling().withYearlyDrop(Percentage.ofPoints(new BigDecimal("100")));

        ForecastResult result = calculator.calculateForecast(input(yearly, 2, List.of(charge(PROGRAMMING, FROM, "1000"), charge(PROGRAMMING, JAN, "1000"))));

        assertThat(amountOf(result.projected(), FROM)).isEqualTo(ars("1000"));
        assertThat(amountOf(result.projected(), JAN)).isEqualTo(ars("0"));
    }

    @Test
    void offerCountsActiveStudentsAndThoseWithTheEnrollmentFeeSettled() {
        List<ForecastEnrollmentStanding> standings = List.of(new ForecastEnrollmentStanding(PROGRAMMING, 1L, true), new ForecastEnrollmentStanding(PROGRAMMING, 2L, false),
                new ForecastEnrollmentStanding(PROGRAMMING, 3L, true), new ForecastEnrollmentStanding(ENGLISH, 4L, true));

        ForecastResult result = calculator.calculateForecast(inputWithOffers(ceiling(), 2, List.of(chargeOf(1L, PROGRAMMING, FROM, "100"), chargeOf(4L, ENGLISH, FROM, "50")),
                standings, List.of()));

        ForecastOfferProjection programming = result.byOffer().stream().filter(offer -> offer.offer().equals(PROGRAMMING)).findFirst().orElseThrow();
        ForecastOfferProjection english = result.byOffer().stream().filter(offer -> offer.offer().equals(ENGLISH)).findFirst().orElseThrow();
        assertThat(programming.activeStudents()).isEqualTo(3);
        assertThat(programming.enrollmentFeePaidStudents()).isEqualTo(2);
        assertThat(english.activeStudents()).isEqualTo(1);
        assertThat(english.enrollmentFeePaidStudents()).isEqualTo(1);
    }

    @Test
    void offerComparesProjectedAgainstThePreviousTwelveMonthsPaid() {
        ForecastResult result = calculator.calculateForecast(inputWithOffers(ceiling(), 2, List.of(chargeOf(1L, PROGRAMMING, FROM, "150"), chargeOf(2L, ENGLISH, FROM, "40")),
                List.of(), List.of(new ForecastOfferPaidFact(PROGRAMMING, ars("100")), new ForecastOfferPaidFact(ENGLISH, ars("80")),
                        new ForecastOfferPaidFact(PROGRAMMING, ars("0.00")))));

        ForecastOfferProjection programming = result.byOffer().stream().filter(offer -> offer.offer().equals(PROGRAMMING)).findFirst().orElseThrow();
        ForecastOfferProjection english = result.byOffer().stream().filter(offer -> offer.offer().equals(ENGLISH)).findFirst().orElseThrow();
        assertThat(programming.previousTwelveMonthsPaid()).isEqualTo(ars("100"));
        assertThat(programming.changeVsPrevious()).contains(SignedPercentage.ofPoints(new BigDecimal("50.00")));
        assertThat(english.changeVsPrevious()).contains(SignedPercentage.ofPoints(new BigDecimal("-50.00")));
    }

    @Test
    void offerWithoutPreviousPaymentsHasNoChange() {
        ForecastResult result = calculator.calculateForecast(input(ceiling(), 2, List.of(charge(PROGRAMMING, FROM, "150"))));

        assertThat(result.byOffer().get(0).previousTwelveMonthsPaid()).isEqualTo(ars("0"));
        assertThat(result.byOffer().get(0).changeVsPrevious()).isEmpty();
    }

    @Test
    void offerWithPreviousPaymentsButNoProjectionStillAppearsWithZeroProjected() {
        ForecastResult result = calculator.calculateForecast(inputWithOffers(ceiling(), 2, List.of(), List.of(), List.of(new ForecastOfferPaidFact(ENGLISH, ars("80")))));

        assertThat(result.byOffer()).hasSize(1);
        assertThat(result.byOffer().get(0).projected()).isEqualTo(ars("0"));
        assertThat(result.byOffer().get(0).changeVsPrevious()).contains(SignedPercentage.ofPoints(new BigDecimal("-100.00")));
    }

    @Test
    void percentagesOutsideZeroToHundredAreRejected() {
        assertThatThrownBy(() -> assumptions("100.01", "0", true)).isInstanceOf(InvalidPercentageException.class);
        assertThatThrownBy(() -> assumptions("0", "-1", true)).isInstanceOf(InvalidPercentageException.class);
    }

    @Test
    void negativeAmountsAreRejected() {
        assertThatThrownBy(() -> new ForecastPaidFact(FROM, ars("-1"))).isInstanceOf(NegativeMoneyAmountException.class);
        assertThatThrownBy(() -> charge(PROGRAMMING, FROM, "-1")).isInstanceOf(NegativeMoneyAmountException.class);
    }

    @Test
    void horizonOfZeroMonthsIsRejected() {
        assertThatThrownBy(() -> input(ceiling(), 0, List.of())).isInstanceOf(IllegalArgumentException.class);
    }
}

package com.red_escuela.backend.billing.reporting.domain;

import net.jqwik.api.Tag;
import com.red_escuela.backend.shared.domain.Money;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static com.red_escuela.backend.billing.reporting.domain.ForecastTestData.*;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-565")
@Tag("D-568")
@Tag("D-569")
class ForecastCalculatorProperties {
    private static final String SEED = "20261221";
    private static final int MONTHS = 6;

    private final ForecastCalculator calculator = new ForecastCalculator();

    @Provide
    Arbitrary<List<ForecastCharge>> charges() {
        Arbitrary<ForecastCharge> one = Arbitraries.integers().between(0, MONTHS - 1).flatMap(offset ->
                Arbitraries.bigDecimals().between(BigDecimal.ZERO, new BigDecimal("500000.00")).ofScale(2).flatMap(amount ->
                        Arbitraries.of(PROGRAMMING, ENGLISH).map(offer -> new ForecastCharge(1L, offer, FROM.plusMonths(offset), Money.of(amount, com.red_escuela.backend.shared.domain.Currency.ARS)))));
        return one.list().ofMaxSize(30);
    }

    @Provide
    Arbitrary<BigDecimal> points() {
        return Arbitraries.bigDecimals().between(BigDecimal.ZERO, new BigDecimal("100.00")).ofScale(2);
    }

    @Provide
    Arbitrary<List<ForecastPaidFact>> paidFacts() {
        return Arbitraries.integers().between(0, 0).flatMap(offset -> Arbitraries.bigDecimals().between(BigDecimal.ZERO, new BigDecimal("100000.00")).ofScale(2)
                .map(amount -> new ForecastPaidFact(FROM, ars(amount.toPlainString())))).list().ofMaxSize(5);
    }

    @Provide
    Arbitrary<List<ForecastIssuedFact>> issuedFacts() {
        return Arbitraries.integers().between(-60, 150).flatMap(days -> Arbitraries.bigDecimals().between(BigDecimal.ZERO, new BigDecimal("100000.00")).ofScale(2)
                .map(amount -> new ForecastIssuedFact(CUTOFF.plusDays(days), ars(amount.toPlainString())))).list().ofMaxSize(5);
    }

    @Provide
    Arbitrary<List<ForecastPossibleFact>> possibleFacts() {
        return Arbitraries.longs().between(0, 500).flatMap(people -> Arbitraries.bigDecimals().between(BigDecimal.ZERO, new BigDecimal("200000.00")).ofScale(2)
                .map(fee -> new ForecastPossibleFact(ForecastPossibleFact.UNPAID_REQUEST, people, ars(fee.toPlainString())))).list().ofMaxSize(5);
    }

    private ForecastResult run(ForecastAssumptions assumptions, List<ForecastPaidFact> paid, List<ForecastIssuedFact> issued, List<ForecastCharge> charges,
                               List<ForecastPossibleFact> possibles) {
        return calculator.calculateForecast(inputWith(assumptions, MONTHS, paid, issued, charges, possibles));
    }

    @Property(seed = SEED)
    void totalIsTheSumOfPaidIssuedAndProjectedLayers(@ForAll("charges") List<ForecastCharge> charges, @ForAll("paidFacts") List<ForecastPaidFact> paid,
                                                     @ForAll("issuedFacts") List<ForecastIssuedFact> issued, @ForAll("points") BigDecimal mora, @ForAll("points") BigDecimal drop) {
        ForecastResult result = run(assumptions(mora.toPlainString(), drop.toPlainString(), true), paid, issued, charges, List.of());

        assertThat(result.total()).isEqualTo(sumOf(result.paid()).plus(sumOf(result.issued())).plus(sumOf(result.projected())));
    }

    @Property(seed = SEED)
    void projectedNeverIncreasesWhenMoraGrows(@ForAll("charges") List<ForecastCharge> charges, @ForAll("points") BigDecimal drop,
                                              @ForAll("points") BigDecimal moraA, @ForAll("points") BigDecimal moraB) {
        BigDecimal low = moraA.min(moraB);
        BigDecimal high = moraA.max(moraB);

        Money withLow = sumOf(run(assumptions(low.toPlainString(), drop.toPlainString(), true), List.of(), List.of(), charges, List.of()).projected());
        Money withHigh = sumOf(run(assumptions(high.toPlainString(), drop.toPlainString(), true), List.of(), List.of(), charges, List.of()).projected());

        assertThat(withHigh.amount()).isLessThanOrEqualTo(withLow.amount());
    }

    @Property(seed = SEED)
    void projectedNeverIncreasesWhenDropGrows(@ForAll("charges") List<ForecastCharge> charges, @ForAll("points") BigDecimal mora,
                                              @ForAll("points") BigDecimal dropA, @ForAll("points") BigDecimal dropB) {
        BigDecimal low = dropA.min(dropB);
        BigDecimal high = dropA.max(dropB);

        Money withLow = sumOf(run(assumptions(mora.toPlainString(), low.toPlainString(), true), List.of(), List.of(), charges, List.of()).projected());
        Money withHigh = sumOf(run(assumptions(mora.toPlainString(), high.toPlainString(), true), List.of(), List.of(), charges, List.of()).projected());

        assertThat(withHigh.amount()).isLessThanOrEqualTo(withLow.amount());
    }

    @Property(seed = SEED)
    void ceilingIsTheMaximumProjectedForAnyAssumptions(@ForAll("charges") List<ForecastCharge> charges, @ForAll("points") BigDecimal mora, @ForAll("points") BigDecimal drop) {
        ForecastResult ceiling = run(ceiling(), List.of(), List.of(), charges, List.of());
        ForecastResult adjusted = run(assumptions(mora.toPlainString(), drop.toPlainString(), true), List.of(), List.of(), charges, List.of());
        Money rawTotal = charges.stream().map(ForecastCharge::amount).reduce(Money.zero(com.red_escuela.backend.shared.domain.Currency.ARS), Money::plus);

        assertThat(ceiling.ceiling()).isTrue();
        assertThat(sumOf(ceiling.projected())).isEqualTo(rawTotal);
        assertThat(sumOf(adjusted.projected()).amount()).isLessThanOrEqualTo(sumOf(ceiling.projected()).amount());
    }

    @Property(seed = SEED)
    void possiblesNeverAlterAnyTotalOrLayer(@ForAll("charges") List<ForecastCharge> charges, @ForAll("possibleFacts") List<ForecastPossibleFact> possibles,
                                            @ForAll("points") BigDecimal mora, @ForAll("points") BigDecimal drop) {
        ForecastAssumptions assumptions = assumptions(mora.toPlainString(), drop.toPlainString(), true);

        ForecastResult with = run(assumptions, List.of(), List.of(), charges, possibles);
        ForecastResult without = run(assumptions, List.of(), List.of(), charges, List.of());

        assertThat(with.total()).isEqualTo(without.total());
        assertThat(with.paid()).isEqualTo(without.paid());
        assertThat(with.issued()).isEqualTo(without.issued());
        assertThat(with.projected()).isEqualTo(without.projected());
        assertThat(with.byOffer()).isEqualTo(without.byOffer());
    }

    @Property(seed = SEED)
    void possibleTotalIsPeopleTimesMonthlyFee(@ForAll("possibleFacts") List<ForecastPossibleFact> possibles) {
        ForecastResult result = run(ceiling(), List.of(), List.of(), List.of(), possibles);

        long requestedPeople = possibles.stream().mapToLong(ForecastPossibleFact::people).sum();
        long groupedPeople = result.possibles().stream().mapToLong(ForecastPossible::people).sum();

        assertThat(groupedPeople).isEqualTo(requestedPeople);
        result.possibles().forEach(possible -> assertThat(possible.total()).isEqualTo(possible.monthlyFee().multipliedBy(possible.people())));
    }

    @Property(seed = SEED)
    void resultDoesNotDependOnTheOrderOfCharges(@ForAll("charges") List<ForecastCharge> charges, @ForAll("points") BigDecimal mora, @ForAll("points") BigDecimal drop,
                                                @ForAll long shuffleSeed) {
        ForecastAssumptions assumptions = assumptions(mora.toPlainString(), drop.toPlainString(), true);
        List<ForecastCharge> shuffled = new ArrayList<>(charges);
        Collections.shuffle(shuffled, new Random(shuffleSeed));

        assertThat(run(assumptions, List.of(), List.of(), shuffled, List.of())).isEqualTo(run(assumptions, List.of(), List.of(), charges, List.of()));
    }

    @Property(seed = SEED)
    void offerSharesAddUpToOneHundredPercentWithinRounding(@ForAll("charges") List<ForecastCharge> charges, @ForAll("points") BigDecimal mora, @ForAll("points") BigDecimal drop) {
        ForecastResult result = run(assumptions(mora.toPlainString(), drop.toPlainString(), true), List.of(), List.of(), charges, List.of());

        BigDecimal sharesTotal = result.byOffer().stream().map(offer -> offer.share().points()).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (sumOf(result.projected()).isZero()) {
            assertThat(sharesTotal).isEqualByComparingTo(BigDecimal.ZERO);
        } else {
            assertThat(sharesTotal.subtract(new BigDecimal("100")).abs()).isLessThanOrEqualTo(new BigDecimal("0.02"));
        }
    }

    @Property(seed = SEED)
    void offerProjectionsAddUpToTheProjectedLayer(@ForAll("charges") List<ForecastCharge> charges, @ForAll("points") BigDecimal mora, @ForAll("points") BigDecimal drop) {
        ForecastResult result = run(assumptions(mora.toPlainString(), drop.toPlainString(), true), List.of(), List.of(), charges, List.of());

        Money byOfferTotal = result.byOffer().stream().map(ForecastOfferProjection::projected).reduce(Money.zero(com.red_escuela.backend.shared.domain.Currency.ARS), Money::plus);
        assertThat(byOfferTotal).isEqualTo(sumOf(result.projected()));
    }

    @Property(seed = SEED)
    void layersAreNeverNegative(@ForAll("charges") List<ForecastCharge> charges, @ForAll("paidFacts") List<ForecastPaidFact> paid,
                                @ForAll("issuedFacts") List<ForecastIssuedFact> issued, @ForAll("points") BigDecimal mora, @ForAll("points") BigDecimal drop) {
        ForecastResult result = run(assumptions(mora.toPlainString(), drop.toPlainString(), false), paid, issued, charges, List.of());

        List<ForecastMonthAmount> everything = new ArrayList<>(result.paid());
        everything.addAll(result.issued());
        everything.addAll(result.projected());
        assertThat(everything).allSatisfy(entry -> assertThat(entry.amount().isNegative()).isFalse());
        assertThat(result.total().isNegative()).isFalse();
    }

    @Property(seed = SEED)
    void roundingDownNeverExceedsTheExactAdjustedAmount(@ForAll("charges") List<ForecastCharge> charges, @ForAll("points") BigDecimal mora, @ForAll("points") BigDecimal drop) {
        ForecastAssumptions assumptions = assumptions(mora.toPlainString(), drop.toPlainString(), true);
        ForecastResult result = run(assumptions, List.of(), List.of(), charges, List.of());

        BigDecimal exact = charges.stream().map(charge -> charge.amount().amount()
                .multiply(assumptions.retentionFactorAt((int) java.time.temporal.ChronoUnit.MONTHS.between(FROM, charge.month())))).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(sumOf(result.projected()).amount()).isLessThanOrEqualTo(exact);
    }
}

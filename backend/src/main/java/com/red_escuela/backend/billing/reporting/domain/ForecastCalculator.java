package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.CurrencyMismatchException;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.domain.SignedPercentage;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

public final class ForecastCalculator {
    private static final int MONEY_SCALE = 2;
    private static final int SHARE_SCALE = 6;

    public ForecastResult calculateForecast(ForecastInput input) {
        requireSingleCurrency(input);
        List<YearMonth> months = IntStream.range(0, input.months()).mapToObj(input.from()::plusMonths).toList();
        YearMonth cutoffMonth = YearMonth.from(input.cutoff());
        Map<YearMonth, Money> paid = emptyLayer(months, input.currency());
        Map<YearMonth, Money> issued = emptyLayer(months, input.currency());
        Map<YearMonth, Money> projected = emptyLayer(months, input.currency());
        Map<ForecastOffer, Map<YearMonth, Money>> projectedByOffer = new LinkedHashMap<>();

        input.paid().stream().filter(fact -> !fact.month().isAfter(cutoffMonth)).forEach(fact -> paid.computeIfPresent(fact.month(), (month, sum) -> sum.plus(fact.amount())));
        input.issued().forEach(fact -> issued.computeIfPresent(issuedMonthOf(fact, input, cutoffMonth), (month, sum) -> sum.plus(fact.pendingAmount())));
        input.charges().stream().filter(charge -> projected.containsKey(charge.month())).forEach(charge -> {
            Money adjusted = adjustedAmountOf(charge, input);
            projected.computeIfPresent(charge.month(), (month, sum) -> sum.plus(adjusted));
            projectedByOffer.computeIfAbsent(charge.offer(), offer -> emptyLayer(months, input.currency()))
                    .computeIfPresent(charge.month(), (month, sum) -> sum.plus(adjusted));
        });

        Money totalProjected = sumOf(projected, input.currency());
        Map<ForecastOffer, Money> previousPaidByOffer = previousPaidOf(input);
        Set<ForecastOffer> offers = new LinkedHashSet<>(projectedByOffer.keySet());
        offers.addAll(previousPaidByOffer.keySet());
        List<ForecastOfferProjection> byOffer = offers.stream()
                .map(offer -> offerProjectionOf(offer, projectedByOffer.getOrDefault(offer, emptyLayer(months, input.currency())), totalProjected, input,
                        previousPaidByOffer.getOrDefault(offer, Money.zero(input.currency()))))
                .sorted(Comparator.comparing((ForecastOfferProjection offer) -> offer.projected().amount()).reversed()
                        .thenComparing(offer -> offer.offer().type()).thenComparing(offer -> offer.offer().id()))
                .toList();
        Money total = sumOf(paid, input.currency()).plus(sumOf(issued, input.currency())).plus(totalProjected);
        return new ForecastResult(input.currency(), input.cutoff(), months, months.contains(cutoffMonth) ? Optional.of(cutoffMonth) : Optional.empty(),
                input.assumptions(), input.assumptions().ceiling(), seriesOf(paid), seriesOf(issued), seriesOf(projected), byOffer,
                possiblesOf(input.possibles()), total, endingsOf(input, months));
    }

    private YearMonth issuedMonthOf(ForecastIssuedFact fact, ForecastInput input, YearMonth cutoffMonth) {
        return fact.dueDate().isBefore(input.cutoff()) ? cutoffMonth : YearMonth.from(fact.dueDate());
    }

    private Money adjustedAmountOf(ForecastCharge charge, ForecastInput input) {
        int monthIndex = (int) ChronoUnit.MONTHS.between(input.from(), charge.month());
        BigDecimal factor = input.assumptions().retentionFactorAt(monthIndex).multiply(input.assumptions().increaseFactorAt(charge.month()));
        BigDecimal adjusted = charge.amount().amount().multiply(factor).setScale(MONEY_SCALE, RoundingMode.DOWN);
        return Money.of(adjusted, input.currency());
    }

    private Map<ForecastOffer, Money> previousPaidOf(ForecastInput input) {
        Map<ForecastOffer, Money> previousPaid = new LinkedHashMap<>();
        input.previousPaid().forEach(fact -> previousPaid.merge(fact.offer(), fact.amount(), Money::plus));
        return previousPaid;
    }

    private ForecastEndings endingsOf(ForecastInput input, List<YearMonth> months) {
        YearMonth horizonEnd = months.get(months.size() - 1);
        Map<Long, List<ForecastCharge>> chargesByEnrollment = new LinkedHashMap<>();
        input.charges().stream().filter(charge -> months.contains(charge.month()))
                .forEach(charge -> chargesByEnrollment.computeIfAbsent(charge.enrollmentId(), enrollmentId -> new ArrayList<>()).add(charge));
        List<Ending> endings = chargesByEnrollment.values().stream()
                .map(charges -> endingOf(charges, input.currency()))
                .filter(ending -> ending.lastMonth().isBefore(horizonEnd))
                .toList();
        Money monthlyAmount = endings.stream().map(Ending::amount).reduce(Money.zero(input.currency()), Money::plus);
        Optional<YearMonth> earliestLastMonth = endings.stream().map(Ending::lastMonth).min(Comparator.naturalOrder());
        return new ForecastEndings(endings.size(), monthlyAmount, earliestLastMonth.map(lastMonth -> lastMonth.plusMonths(1)));
    }

    private Ending endingOf(List<ForecastCharge> enrollmentCharges, Currency currency) {
        YearMonth lastMonth = enrollmentCharges.stream().map(ForecastCharge::month).max(Comparator.naturalOrder()).orElseThrow();
        Money amount = enrollmentCharges.stream().filter(charge -> charge.month().equals(lastMonth)).map(ForecastCharge::amount)
                .reduce(Money.zero(currency), Money::plus);
        return new Ending(lastMonth, amount);
    }

    private record Ending(YearMonth lastMonth, Money amount) {
    }

    private ForecastOfferProjection offerProjectionOf(ForecastOffer offer, Map<YearMonth, Money> monthly, Money totalProjected, ForecastInput input,
                                                      Money previousPaid) {
        Currency currency = input.currency();
        Money offerTotal = sumOf(monthly, currency);
        long activeStudents = input.enrollments().stream().filter(enrollment -> enrollment.offer().equals(offer)).count();
        long feePaidStudents = input.enrollments().stream().filter(enrollment -> enrollment.offer().equals(offer) && enrollment.enrollmentFeeSettled()).count();
        Percentage share = totalProjected.isZero() ? Percentage.ofFraction(BigDecimal.ZERO)
                : Percentage.ofFraction(offerTotal.amount().divide(totalProjected.amount(), SHARE_SCALE, RoundingMode.HALF_UP));
        return new ForecastOfferProjection(offer, offerTotal, share, seriesOf(monthly), activeStudents, feePaidStudents, previousPaid,
                SignedPercentage.changeBetween(previousPaid, offerTotal));
    }

    private List<ForecastPossible> possiblesOf(List<ForecastPossibleFact> facts) {
        Map<PossibleGroup, Long> peopleByGroup = new LinkedHashMap<>();
        facts.forEach(fact -> peopleByGroup.merge(new PossibleGroup(fact.stage(), fact.monthlyFee()), fact.people(), Long::sum));
        return peopleByGroup.entrySet().stream()
                .map(entry -> possibleOf(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing((ForecastPossible possible) -> possible.total().amount()).reversed().thenComparing(ForecastPossible::stage))
                .toList();
    }

    private ForecastPossible possibleOf(PossibleGroup group, long people) {
        return new ForecastPossible(group.stage(), people, group.monthlyFee(), group.monthlyFee().multipliedBy(people));
    }

    private record PossibleGroup(String stage, Money monthlyFee) {
    }

    private Map<YearMonth, Money> emptyLayer(List<YearMonth> months, Currency currency) {
        Map<YearMonth, Money> layer = new LinkedHashMap<>();
        months.forEach(month -> layer.put(month, Money.zero(currency)));
        return layer;
    }

    private List<ForecastMonthAmount> seriesOf(Map<YearMonth, Money> layer) {
        List<ForecastMonthAmount> series = new ArrayList<>();
        layer.forEach((month, amount) -> series.add(new ForecastMonthAmount(month, amount)));
        return series;
    }

    private Money sumOf(Map<YearMonth, Money> layer, Currency currency) {
        return layer.values().stream().reduce(Money.zero(currency), Money::plus);
    }

    private void requireSingleCurrency(ForecastInput input) {
        Currency expected = input.currency();
        input.paid().forEach(fact -> requireCurrency(expected, fact.amount()));
        input.issued().forEach(fact -> requireCurrency(expected, fact.pendingAmount()));
        input.charges().forEach(charge -> requireCurrency(expected, charge.amount()));
        input.possibles().forEach(fact -> requireCurrency(expected, fact.monthlyFee()));
        input.previousPaid().forEach(fact -> requireCurrency(expected, fact.amount()));
    }

    private void requireCurrency(Currency expected, Money money) {
        if (money.currency() != expected) {
            throw new CurrencyMismatchException(expected, money.currency());
        }
    }
}

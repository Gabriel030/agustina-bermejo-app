package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

final class ForecastTestData {
    static final LocalDate CUTOFF = LocalDate.of(2026, 12, 21);
    static final YearMonth FROM = YearMonth.of(2026, 12);
    static final ForecastOffer PROGRAMMING = new ForecastOffer(ForecastOfferType.PROGRAM, 12L, "Tecnicatura en Programación");
    static final ForecastOffer ENGLISH = new ForecastOffer(ForecastOfferType.COURSE, 7L, "Inglés");

    private ForecastTestData() {
    }

    static Money ars(String amount) {
        return Money.of(new BigDecimal(amount), Currency.ARS);
    }

    static Money usd(String amount) {
        return Money.of(new BigDecimal(amount), Currency.USD);
    }

    static ForecastAssumptions assumptions(String mora, String drop, boolean scheduledIncreases) {
        return ForecastAssumptions.ofPoints(new BigDecimal(mora), new BigDecimal(drop), scheduledIncreases);
    }

    static ForecastAssumptions ceiling() {
        return assumptions("0", "0", true);
    }

    static ForecastCharge charge(ForecastOffer offer, YearMonth month, String amount) {
        return new ForecastCharge(1L, offer, month, ars(amount));
    }

    static ForecastCharge chargeOf(Long enrollmentId, ForecastOffer offer, YearMonth month, String amount) {
        return new ForecastCharge(enrollmentId, offer, month, ars(amount));
    }

    static ForecastInput inputWithOffers(ForecastAssumptions assumptions, int months, List<ForecastCharge> charges, List<ForecastEnrollmentStanding> enrollments,
                                         List<ForecastOfferPaidFact> previousPaid) {
        return new ForecastInput(Currency.ARS, FROM, months, CUTOFF, assumptions, List.of(), List.of(), charges, List.of(), enrollments, previousPaid);
    }

    static ForecastInput input(ForecastAssumptions assumptions, int months, List<ForecastCharge> charges) {
        return new ForecastInput(Currency.ARS, FROM, months, CUTOFF, assumptions, List.of(), List.of(), charges, List.of());
    }

    static ForecastInput inputWith(ForecastAssumptions assumptions, int months, List<ForecastPaidFact> paid, List<ForecastIssuedFact> issued,
                                   List<ForecastCharge> charges, List<ForecastPossibleFact> possibles) {
        return new ForecastInput(Currency.ARS, FROM, months, CUTOFF, assumptions, paid, issued, charges, possibles);
    }

    static Money amountOf(List<ForecastMonthAmount> series, YearMonth month) {
        return series.stream().filter(entry -> entry.month().equals(month)).findFirst().orElseThrow().amount();
    }

    static Money sumOf(List<ForecastMonthAmount> series) {
        return series.stream().map(ForecastMonthAmount::amount).reduce(Money.zero(Currency.ARS), Money::plus);
    }
}

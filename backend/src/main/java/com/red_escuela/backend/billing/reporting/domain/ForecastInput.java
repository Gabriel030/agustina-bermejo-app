package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Currency;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;

public record ForecastInput(Currency currency, YearMonth from, int months, LocalDate cutoff, ForecastAssumptions assumptions,
                            List<ForecastPaidFact> paid, List<ForecastIssuedFact> issued, List<ForecastCharge> charges, List<ForecastPossibleFact> possibles,
                            List<ForecastEnrollmentStanding> enrollments, List<ForecastOfferPaidFact> previousPaid) {

    public ForecastInput {
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(cutoff, "cutoff");
        Objects.requireNonNull(assumptions, "assumptions");
        if (months < 1) {
            throw new IllegalArgumentException("months must be at least 1");
        }
        paid = List.copyOf(paid);
        issued = List.copyOf(issued);
        charges = List.copyOf(charges);
        possibles = List.copyOf(possibles);
        enrollments = List.copyOf(enrollments);
        previousPaid = List.copyOf(previousPaid);
    }

    public ForecastInput(Currency currency, YearMonth from, int months, LocalDate cutoff, ForecastAssumptions assumptions, List<ForecastPaidFact> paid,
                         List<ForecastIssuedFact> issued, List<ForecastCharge> charges, List<ForecastPossibleFact> possibles) {
        this(currency, from, months, cutoff, assumptions, paid, issued, charges, possibles, List.of(), List.of());
    }
}

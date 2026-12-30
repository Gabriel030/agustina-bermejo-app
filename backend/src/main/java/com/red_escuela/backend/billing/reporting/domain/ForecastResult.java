package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

public record ForecastResult(Currency currency, LocalDate cutoff, List<YearMonth> months, Optional<YearMonth> partialMonth, ForecastAssumptions assumptions,
                             boolean ceiling, List<ForecastMonthAmount> paid, List<ForecastMonthAmount> issued, List<ForecastMonthAmount> projected,
                             List<ForecastOfferProjection> byOffer, List<ForecastPossible> possibles, Money total, ForecastEndings endings) {

    public ForecastResult {
        months = List.copyOf(months);
        paid = List.copyOf(paid);
        issued = List.copyOf(issued);
        projected = List.copyOf(projected);
        byOffer = List.copyOf(byOffer);
        possibles = List.copyOf(possibles);
    }
}

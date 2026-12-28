package com.red_escuela.backend.billing.reporting.dto;

import com.red_escuela.backend.billing.reporting.domain.ForecastAssumptions;
import com.red_escuela.backend.billing.reporting.domain.ForecastEndings;
import com.red_escuela.backend.billing.reporting.domain.ForecastMonthAmount;
import com.red_escuela.backend.billing.reporting.domain.ForecastOfferProjection;
import com.red_escuela.backend.billing.reporting.domain.ForecastOfferType;
import com.red_escuela.backend.billing.reporting.domain.ForecastPossible;
import com.red_escuela.backend.billing.reporting.domain.ForecastResult;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.domain.SignedPercentage;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public record BillingForecastResponse(Currency currency, LocalDate cutoffDate, List<String> months,
                                      @Schema(pattern = MONTH_PATTERN, nullable = true) String partialMonth, Assumptions assumptions, boolean ceiling,
                                      Layers layers, List<OfferProjection> byOffer, List<Possible> possibles, Money total, Endings endings) {

    private static final String MONTH_PATTERN = "^\\d{4}-\\d{2}$";

    public static BillingForecastResponse from(ForecastResult result) {
        ForecastAssumptions source = result.assumptions();
        Assumptions assumptions = new Assumptions(source.moraPercent(), source.dropPercent(), source.scheduledIncreases(), source.dropPercentYear().orElse(null),
                source.increasePercent(), source.increaseFrom().map(YearMonth::toString).orElse(null));
        Layers layers = new Layers(monthAmountsOf(result.paid()), monthAmountsOf(result.issued()), monthAmountsOf(result.projected()));
        return new BillingForecastResponse(result.currency(), result.cutoff(), result.months().stream().map(YearMonth::toString).toList(),
                result.partialMonth().map(YearMonth::toString).orElse(null), assumptions, result.ceiling(), layers,
                result.byOffer().stream().map(OfferProjection::from).toList(), result.possibles().stream().map(Possible::from).toList(), result.total(), Endings.from(result.endings()));
    }

    private static List<MonthAmount> monthAmountsOf(List<ForecastMonthAmount> series) {
        return series.stream().map(MonthAmount::from).toList();
    }

    @Schema(name = "ForecastAssumptions")
    public record Assumptions(Percentage moraPercent, Percentage dropPercent, boolean scheduledIncreases,
                              @Schema(nullable = true) Percentage yearlyDropPercent, Percentage increasePercent,
                              @Schema(pattern = MONTH_PATTERN, nullable = true) String increaseFrom) {
    }

    public record Endings(long people, Money monthlyAmount, @Schema(pattern = MONTH_PATTERN, nullable = true) String firstMonth) {

        static Endings from(ForecastEndings endings) {
            return new Endings(endings.people(), endings.monthlyAmount(), endings.firstMonth().map(YearMonth::toString).orElse(null));
        }
    }

    public record Layers(List<MonthAmount> paid, List<MonthAmount> issued, List<MonthAmount> projected) {
    }

    public record MonthAmount(@Schema(pattern = MONTH_PATTERN) String month, Money amount) {

        static MonthAmount from(ForecastMonthAmount monthAmount) {
            return new MonthAmount(monthAmount.month().toString(), monthAmount.amount());
        }
    }

    public record OfferProjection(ForecastOfferType offerType, Long offerId, String name, Money projected, Percentage sharePercent, List<MonthAmount> monthly,
                                 long activeStudents, long enrollmentFeePaidStudents, Money previousTwelveMonthsPaid,
                                 @Schema(nullable = true) SignedPercentage changeVsPreviousPercent) {

        static OfferProjection from(ForecastOfferProjection projection) {
            return new OfferProjection(projection.offer().type(), projection.offer().id(), projection.offer().name(), projection.projected(),
                    projection.share(), monthAmountsOf(projection.monthly()), projection.activeStudents(), projection.enrollmentFeePaidStudents(),
                    projection.previousTwelveMonthsPaid(), projection.changeVsPrevious().orElse(null));
        }
    }

    public record Possible(String stage, long people, Money monthlyFee, Money total) {

        static Possible from(ForecastPossible possible) {
            return new Possible(possible.stage(), possible.people(), possible.monthlyFee(), possible.total());
        }
    }
}

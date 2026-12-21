package com.red_escuela.backend.billing.reporting.usecase;

import com.red_escuela.backend.billing.reporting.domain.ForecastAssumptions;
import com.red_escuela.backend.billing.reporting.domain.ForecastCalculator;
import com.red_escuela.backend.billing.reporting.domain.ForecastEnrollmentRef;
import com.red_escuela.backend.billing.reporting.domain.ForecastInput;
import com.red_escuela.backend.billing.reporting.domain.ForecastProjection;
import com.red_escuela.backend.billing.reporting.domain.ForecastResult;
import com.red_escuela.backend.billing.reporting.domain.MetricFilter;
import com.red_escuela.backend.billing.reporting.domain.MonthRange;
import com.red_escuela.backend.billing.reporting.exception.InvalidForecastRequestException;
import com.red_escuela.backend.billing.reporting.service.ForecastChargeProjector;
import com.red_escuela.backend.billing.reporting.service.ForecastFactsReader;
import com.red_escuela.backend.billing.reporting.service.MetricCurrencyResolver;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.time.ApplicationTime;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@UseCase
public class GetBillingForecastService implements GetBillingForecastUseCase {

    static final int DEFAULT_MONTHS = 12;
    static final int MAXIMUM_MONTHS = 24;

    private final ForecastCalculator calculator = new ForecastCalculator();
    private final MetricCurrencyResolver currencyResolver;
    private final ForecastFactsReader factsReader;
    private final ForecastChargeProjector projector;
    private final MeterRegistry meterRegistry;

    public GetBillingForecastService(MetricCurrencyResolver currencyResolver, ForecastFactsReader factsReader, ForecastChargeProjector projector,
                                     MeterRegistry meterRegistry) {
        this.currencyResolver = currencyResolver;
        this.factsReader = factsReader;
        this.projector = projector;
        this.meterRegistry = meterRegistry;
    }

    @Override
    public ForecastResult getBillingForecast(GetBillingForecastCommand command) {
        int months = Optional.ofNullable(command.months()).orElse(DEFAULT_MONTHS);
        requireValid(command, months);
        ForecastAssumptions assumptions = assumptionsOf(command);
        LocalDate cutoff = ApplicationTime.today();
        YearMonth from = Optional.ofNullable(command.from()).orElse(YearMonth.from(cutoff));
        MetricFilter filter = new MetricFilter(new MonthRange(from, from.plusMonths(months - 1L)), currencyResolver.resolve(command.currency()),
                command.programId(), command.courseId(), null);
        Timer.Sample sample = Timer.start(meterRegistry);
        try {
            ForecastProjection projection = projectionOf(filter, assumptions, cutoff);
            ForecastInput input = new ForecastInput(filter.currency(), from, months, cutoff, assumptions, factsReader.findPaid(filter),
                    factsReader.findIssuedPending(filter), projection.charges(), projection.possibles());
            return calculator.calculateForecast(input);
        } finally {
            sample.stop(Timer.builder("billing.reporting.forecast").register(meterRegistry));
        }
    }

    private void requireValid(GetBillingForecastCommand command, int months) {
        if (months < 1 || months > MAXIMUM_MONTHS) {
            throw InvalidForecastRequestException.monthsOutOfRange(months, MAXIMUM_MONTHS);
        }
        if (command.programId() != null && command.courseId() != null) {
            throw InvalidForecastRequestException.programAndCourseTogether();
        }
    }

    private ForecastAssumptions assumptionsOf(GetBillingForecastCommand command) {
        BigDecimal moraPoints = Optional.ofNullable(command.moraPercent()).orElse(BigDecimal.ZERO);
        BigDecimal dropPoints = Optional.ofNullable(command.dropPercent()).orElse(BigDecimal.ZERO);
        boolean scheduledIncreases = Optional.ofNullable(command.scheduledIncreases()).orElse(true);
        return ForecastAssumptions.ofPoints(moraPoints, dropPoints, scheduledIncreases);
    }

    private ForecastProjection projectionOf(MetricFilter filter, ForecastAssumptions assumptions, LocalDate cutoff) {
        YearMonth cutoffMonth = YearMonth.from(cutoff);
        YearMonth last = filter.range().to();
        if (cutoffMonth.isAfter(last)) {
            return new ForecastProjection(List.of(), List.of(), List.of());
        }
        YearMonth start = filter.range().from().isBefore(cutoffMonth) ? cutoffMonth : filter.range().from();
        int projectedMonths = (int) ChronoUnit.MONTHS.between(start, last) + 1;
        List<ForecastEnrollmentRef> enrollments = factsReader.findActiveEnrollments(filter.currency(), filter.programId(), filter.courseId());
        return projector.project(enrollments, start, projectedMonths, assumptions, cutoff);
    }
}

package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.billing.reporting.domain.ForecastAssumptions;
import com.red_escuela.backend.billing.reporting.domain.ForecastCalculator;
import com.red_escuela.backend.billing.reporting.domain.ForecastEnrollmentRef;
import com.red_escuela.backend.billing.reporting.domain.ForecastInput;
import com.red_escuela.backend.billing.reporting.domain.ForecastProjection;
import com.red_escuela.backend.billing.reporting.domain.ForecastRequest;
import com.red_escuela.backend.billing.reporting.domain.ForecastResult;
import com.red_escuela.backend.billing.reporting.domain.MetricFilter;
import com.red_escuela.backend.billing.reporting.domain.MonthRange;
import com.red_escuela.backend.billing.reporting.exception.InvalidForecastRequestException;
import com.red_escuela.backend.shared.time.ApplicationTime;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Component
public class BillingForecastAssembler {

    public static final int DEFAULT_MONTHS = 12;
    public static final int MAXIMUM_MONTHS = 24;

    private final ForecastCalculator calculator = new ForecastCalculator();
    private final MetricCurrencyResolver currencyResolver;
    private final ForecastFactsReader factsReader;
    private final ForecastChargeProjector projector;
    private final MeterRegistry meterRegistry;

    public BillingForecastAssembler(MetricCurrencyResolver currencyResolver, ForecastFactsReader factsReader, ForecastChargeProjector projector,
                                    MeterRegistry meterRegistry) {
        this.currencyResolver = currencyResolver;
        this.factsReader = factsReader;
        this.projector = projector;
        this.meterRegistry = meterRegistry;
    }

    public ForecastResult assembleForecast(ForecastRequest request) {
        int months = Optional.ofNullable(request.months()).orElse(DEFAULT_MONTHS);
        requireValid(request, months);
        ForecastAssumptions assumptions = assumptionsOf(request);
        LocalDate cutoff = ApplicationTime.today();
        YearMonth from = Optional.ofNullable(request.from()).orElse(YearMonth.from(cutoff));
        MetricFilter filter = new MetricFilter(new MonthRange(from, from.plusMonths(months - 1L)), currencyResolver.resolve(request.currency()),
                request.programId(), request.courseId(), null);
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

    private void requireValid(ForecastRequest request, int months) {
        if (months < 1 || months > MAXIMUM_MONTHS) {
            throw InvalidForecastRequestException.monthsOutOfRange(months, MAXIMUM_MONTHS);
        }
        if (request.programId() != null && request.courseId() != null) {
            throw InvalidForecastRequestException.programAndCourseTogether();
        }
    }

    private ForecastAssumptions assumptionsOf(ForecastRequest request) {
        BigDecimal moraPoints = Optional.ofNullable(request.moraPercent()).orElse(BigDecimal.ZERO);
        BigDecimal dropPoints = Optional.ofNullable(request.dropPercent()).orElse(BigDecimal.ZERO);
        boolean scheduledIncreases = Optional.ofNullable(request.scheduledIncreases()).orElse(true);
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

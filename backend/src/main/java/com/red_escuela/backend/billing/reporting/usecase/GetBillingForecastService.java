package com.red_escuela.backend.billing.reporting.usecase;

import com.red_escuela.backend.billing.reporting.domain.ForecastRequest;
import com.red_escuela.backend.billing.reporting.domain.ForecastResult;
import com.red_escuela.backend.billing.reporting.service.BillingForecastAssembler;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetBillingForecastService implements GetBillingForecastUseCase {

    private final BillingForecastAssembler forecastAssembler;

    public GetBillingForecastService(BillingForecastAssembler forecastAssembler) {
        this.forecastAssembler = forecastAssembler;
    }

    @Override
    public ForecastResult getBillingForecast(GetBillingForecastCommand command) {
        ForecastRequest request = new ForecastRequest(command.from(), command.months(), command.currency(), command.programId(), command.courseId(),
                command.moraPercent(), command.dropPercent(), command.scheduledIncreases(), command.dropPercentYear(), command.increasePercent(),
                command.increaseFrom());
        return forecastAssembler.assembleForecast(request);
    }
}

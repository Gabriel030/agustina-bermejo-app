package com.red_escuela.backend.billing.reporting.usecase;

import com.red_escuela.backend.billing.reporting.domain.ForecastResult;

public interface GetBillingForecastUseCase {

    ForecastResult getBillingForecast(GetBillingForecastCommand command);
}

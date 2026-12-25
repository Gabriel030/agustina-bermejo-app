package com.red_escuela.backend.billing.reporting.controller;

import com.red_escuela.backend.billing.reporting.dto.BillingForecastResponse;
import com.red_escuela.backend.billing.reporting.usecase.GetBillingForecastCommand;
import com.red_escuela.backend.billing.reporting.usecase.GetBillingForecastUseCase;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.YearMonth;

@RestController
@RequiresModule(RequiresModule.BILLING)
@RequestMapping("/billing/forecast")
public class BillingForecastController {

    private final GetBillingForecastUseCase getBillingForecast;

    public BillingForecastController(GetBillingForecastUseCase getBillingForecast) {
        this.getBillingForecast = getBillingForecast;
    }

    @GetMapping
    @RequiresPermission(code = "billing.read_billing_metrics")
    public BillingForecastResponse getForecast(@RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth from,
                                               @RequestParam(required = false) Integer months,
                                               @RequestParam(required = false) Currency currency,
                                               @RequestParam(required = false) Long programId,
                                               @RequestParam(required = false) Long courseId,
                                               @RequestParam(required = false) BigDecimal moraPercent,
                                               @RequestParam(required = false) BigDecimal dropPercent,
                                               @RequestParam(required = false) Boolean scheduledIncreases,
                                               @RequestParam(required = false) BigDecimal dropPercentYear,
                                               @RequestParam(required = false) BigDecimal increasePercent,
                                               @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth increaseFrom) {
        return BillingForecastResponse.from(getBillingForecast.getBillingForecast(
                new GetBillingForecastCommand(from, months, currency, programId, courseId, moraPercent, dropPercent, scheduledIncreases,
                        dropPercentYear, increasePercent, increaseFrom)));
    }
}

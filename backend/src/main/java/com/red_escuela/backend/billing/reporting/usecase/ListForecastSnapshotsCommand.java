package com.red_escuela.backend.billing.reporting.usecase;

import com.red_escuela.backend.shared.domain.Currency;

public record ListForecastSnapshotsCommand(Currency currency, int page, int size) {
}

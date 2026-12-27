package com.red_escuela.backend.billing.reporting.exception;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.exception.ConflictException;

import java.time.YearMonth;

public class ForecastSnapshotAlreadySavedException extends ConflictException {

    private static final String MESSAGE_FORMAT = "Ya hay una foto de la proyección en %s para ese alcance con el mes de corte %s";

    private ForecastSnapshotAlreadySavedException(String message) {
        super(message);
    }

    private ForecastSnapshotAlreadySavedException(String message, Throwable cause) {
        super(message, cause);
    }

    public static ForecastSnapshotAlreadySavedException of(Currency currency, YearMonth cutoffMonth) {
        return new ForecastSnapshotAlreadySavedException(String.format(MESSAGE_FORMAT, currency, cutoffMonth));
    }

    public static ForecastSnapshotAlreadySavedException of(Currency currency, YearMonth cutoffMonth, Throwable cause) {
        return new ForecastSnapshotAlreadySavedException(String.format(MESSAGE_FORMAT, currency, cutoffMonth), cause);
    }
}

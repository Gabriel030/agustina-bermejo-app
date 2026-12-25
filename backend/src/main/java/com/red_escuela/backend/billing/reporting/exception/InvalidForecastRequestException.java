package com.red_escuela.backend.billing.reporting.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class InvalidForecastRequestException extends BadRequestException {

    private InvalidForecastRequestException(String message) {
        super(message);
    }

    public static InvalidForecastRequestException monthsOutOfRange(int months, int maximum) {
        return new InvalidForecastRequestException("La proyección debe abarcar entre 1 y " + maximum + " meses, se pidieron " + months);
    }

    public static InvalidForecastRequestException dropPercentAndDropPercentYearTogether() {
        return new InvalidForecastRequestException("La proyección admite la baja mensual o la baja anual, no las dos a la vez");
    }

    public static InvalidForecastRequestException programAndCourseTogether() {
        return new InvalidForecastRequestException("La proyección se filtra por una carrera o por un curso, no por los dos a la vez");
    }
}

package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class InvalidTeacherReportPeriodException extends BadRequestException {
    public InvalidTeacherReportPeriodException() {
        super("El período del reporte es inválido: la fecha desde no puede ser posterior a la fecha hasta");
    }
}

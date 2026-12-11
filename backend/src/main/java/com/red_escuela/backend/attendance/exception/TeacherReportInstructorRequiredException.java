package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class TeacherReportInstructorRequiredException extends BadRequestException {
    public TeacherReportInstructorRequiredException() {
        super("Hay que indicar de qué docente se pide el reporte");
    }
}

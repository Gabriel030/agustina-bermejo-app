package com.red_escuela.backend.analytics.usecase.attendancerisk;

import com.red_escuela.backend.analytics.specialist.AttendanceRiskExporter;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.export.ExportedFile;

@UseCase
public class ExportAttendanceRiskService implements ExportAttendanceRiskUseCase {

    private final AttendanceRiskExporter attendanceRiskExporter;

    public ExportAttendanceRiskService(AttendanceRiskExporter attendanceRiskExporter) {
        this.attendanceRiskExporter = attendanceRiskExporter;
    }

    @Override
    public ExportedFile export(ExportAttendanceRiskCommand command) {
        return attendanceRiskExporter.export(command.programId(), command.termId(), command.status(), command.query(),
                command.sort(), command.descending());
    }
}

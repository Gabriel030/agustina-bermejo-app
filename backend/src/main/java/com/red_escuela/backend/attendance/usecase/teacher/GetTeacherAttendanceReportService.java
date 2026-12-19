package com.red_escuela.backend.attendance.usecase.teacher;

import com.red_escuela.backend.attendance.dto.TeacherAttendanceReportResponse;
import com.red_escuela.backend.attendance.specialist.TeacherAttendanceReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetTeacherAttendanceReportService implements GetTeacherAttendanceReportUseCase {
    private final TeacherAttendanceReader reader;

    public GetTeacherAttendanceReportService(TeacherAttendanceReader reader) {
        this.reader = reader;
    }

    @Override
    public TeacherAttendanceReportResponse getTeacherAttendanceReport(GetTeacherAttendanceReportCommand command) {
        return reader.report(command.requestedInstructorId(), command.instructorIdIfDocente(), command.from(), command.to());
    }
}

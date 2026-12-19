package com.red_escuela.backend.attendance.usecase.teacher;

import com.red_escuela.backend.attendance.dto.TeacherAttendanceReportResponse;

public interface GetTeacherAttendanceReportUseCase {
    TeacherAttendanceReportResponse getTeacherAttendanceReport(GetTeacherAttendanceReportCommand command);
}

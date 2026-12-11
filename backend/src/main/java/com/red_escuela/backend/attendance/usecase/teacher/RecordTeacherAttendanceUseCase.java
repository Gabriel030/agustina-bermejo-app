package com.red_escuela.backend.attendance.usecase.teacher;

import com.red_escuela.backend.attendance.dto.TeacherAttendanceResponse;

public interface RecordTeacherAttendanceUseCase {
    TeacherAttendanceResponse recordTeacherAttendance(RecordTeacherAttendanceCommand command);
}

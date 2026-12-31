package com.red_escuela.backend.attendance.usecase.cover;

import com.red_escuela.backend.attendance.dto.TeacherAttendanceResponse;

public interface RecordCoveringTeacherAttendanceUseCase {
    TeacherAttendanceResponse execute(RecordCoveringTeacherAttendanceCommand command);
}

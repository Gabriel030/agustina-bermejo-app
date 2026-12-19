package com.red_escuela.backend.attendance.usecase.teacher;

import com.red_escuela.backend.attendance.dto.TeacherAttendanceResponse;

import java.util.List;

public interface ListClassSessionTeacherAttendanceUseCase {
    List<TeacherAttendanceResponse> listClassSessionTeacherAttendance(ListClassSessionTeacherAttendanceCommand command);
}

package com.red_escuela.backend.attendance.usecase.teacher;

import com.red_escuela.backend.attendance.dto.TeacherAttendanceResponse;
import com.red_escuela.backend.attendance.specialist.TeacherAttendanceReader;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListClassSessionTeacherAttendanceService implements ListClassSessionTeacherAttendanceUseCase {
    private final TeacherAttendanceReader reader;

    public ListClassSessionTeacherAttendanceService(TeacherAttendanceReader reader) {
        this.reader = reader;
    }

    @Override
    public List<TeacherAttendanceResponse> listClassSessionTeacherAttendance(ListClassSessionTeacherAttendanceCommand command) {
        return reader.listOfClassSession(command.classSessionId(), command.instructorIdIfDocente());
    }
}

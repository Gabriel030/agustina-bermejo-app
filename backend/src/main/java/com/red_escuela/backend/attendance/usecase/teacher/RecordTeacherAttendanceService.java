package com.red_escuela.backend.attendance.usecase.teacher;

import com.red_escuela.backend.attendance.dto.TeacherAttendanceResponse;
import com.red_escuela.backend.attendance.specialist.TeacherAttendanceRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RecordTeacherAttendanceService implements RecordTeacherAttendanceUseCase {
    private final TeacherAttendanceRecorder recorder;

    public RecordTeacherAttendanceService(TeacherAttendanceRecorder recorder) {
        this.recorder = recorder;
    }

    @Override
    public TeacherAttendanceResponse recordTeacherAttendance(RecordTeacherAttendanceCommand command) {
        return recorder.record(command.classSessionId(), command.instructorId(), command.status(),
                command.arrivalTime(), command.justificationReason());
    }
}

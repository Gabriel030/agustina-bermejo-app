package com.red_escuela.backend.attendance.usecase.cover;

import com.red_escuela.backend.attendance.dto.TeacherAttendanceResponse;
import com.red_escuela.backend.attendance.specialist.CoveringTeacherAttendanceTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RecordCoveringTeacherAttendanceService implements RecordCoveringTeacherAttendanceUseCase {

    private final CoveringTeacherAttendanceTransaction transaction;

    public RecordCoveringTeacherAttendanceService(CoveringTeacherAttendanceTransaction transaction) {
        this.transaction = transaction;
    }

    @Override
    public TeacherAttendanceResponse execute(RecordCoveringTeacherAttendanceCommand command) {
        return transaction.record(command.kind(), command.sectionId(), command.classDate(), command.instructorId(),
                command.status(), command.arrivalTime(), command.justificationReason());
    }
}

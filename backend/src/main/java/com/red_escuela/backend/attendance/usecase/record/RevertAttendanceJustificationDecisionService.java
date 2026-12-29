package com.red_escuela.backend.attendance.usecase.record;

import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.specialist.RevertAttendanceJustificationDecisionTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RevertAttendanceJustificationDecisionService implements RevertAttendanceJustificationDecisionUseCase {

    private final RevertAttendanceJustificationDecisionTransaction revertTransaction;

    public RevertAttendanceJustificationDecisionService(RevertAttendanceJustificationDecisionTransaction revertTransaction) {
        this.revertTransaction = revertTransaction;
    }

    @Override
    public Attendance revert(RevertAttendanceJustificationDecisionCommand command) {
        return revertTransaction.revert(command.attendanceId(), command.reason());
    }
}

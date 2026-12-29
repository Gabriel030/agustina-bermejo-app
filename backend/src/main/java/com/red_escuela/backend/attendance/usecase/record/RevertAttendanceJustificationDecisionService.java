package com.red_escuela.backend.attendance.usecase.record;

import com.red_escuela.backend.attendance.dto.AttendanceResponse;
import com.red_escuela.backend.attendance.service.RevertAttendanceJustificationDecisionTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RevertAttendanceJustificationDecisionService implements RevertAttendanceJustificationDecisionUseCase {

    private final RevertAttendanceJustificationDecisionTransaction revertTransaction;

    public RevertAttendanceJustificationDecisionService(RevertAttendanceJustificationDecisionTransaction revertTransaction) {
        this.revertTransaction = revertTransaction;
    }

    @Override
    public AttendanceResponse revert(RevertAttendanceJustificationDecisionCommand command) {
        return revertTransaction.revert(command.attendanceId(), command.reason());
    }
}

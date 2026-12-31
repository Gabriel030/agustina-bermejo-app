package com.red_escuela.backend.attendance.usecase.cover;

import com.red_escuela.backend.attendance.dto.AttendanceResponse;
import com.red_escuela.backend.attendance.specialist.CoveringAttendanceLoadTransaction;
import com.red_escuela.backend.shared.UseCase;
import java.util.List;

@UseCase
public class LoadCoveringAttendanceService implements LoadCoveringAttendanceUseCase {

    private final CoveringAttendanceLoadTransaction transaction;

    public LoadCoveringAttendanceService(CoveringAttendanceLoadTransaction transaction) {
        this.transaction = transaction;
    }

    @Override
    public List<AttendanceResponse> execute(LoadCoveringAttendanceCommand command) {
        return transaction.load(command.kind(), command.sectionId(), command.request());
    }
}

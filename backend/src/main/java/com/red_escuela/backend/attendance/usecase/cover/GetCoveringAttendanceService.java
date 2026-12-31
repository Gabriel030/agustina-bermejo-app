package com.red_escuela.backend.attendance.usecase.cover;

import com.red_escuela.backend.attendance.dto.CoveringAttendanceResponse;
import com.red_escuela.backend.attendance.specialist.CoveringAttendanceReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetCoveringAttendanceService implements GetCoveringAttendanceUseCase {

    private final CoveringAttendanceReader reader;

    public GetCoveringAttendanceService(CoveringAttendanceReader reader) {
        this.reader = reader;
    }

    @Override
    public CoveringAttendanceResponse execute(GetCoveringAttendanceCommand command) {
        return reader.read(command.kind(), command.sectionId(), command.classDate());
    }
}

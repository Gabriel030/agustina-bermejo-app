package com.red_escuela.backend.attendance.usecase.cover;

import com.red_escuela.backend.attendance.dto.CoveringAttendanceResponse;

public interface GetCoveringAttendanceUseCase {
    CoveringAttendanceResponse execute(GetCoveringAttendanceCommand command);
}

package com.red_escuela.backend.attendance.usecase.cover;

import com.red_escuela.backend.attendance.dto.AttendanceResponse;
import java.util.List;

public interface LoadCoveringAttendanceUseCase {
    List<AttendanceResponse> execute(LoadCoveringAttendanceCommand command);
}

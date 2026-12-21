package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.AttendanceRegimeResponse;

public interface GetProgramAttendanceRegimeUseCase {
    AttendanceRegimeResponse execute(Long programId);
}

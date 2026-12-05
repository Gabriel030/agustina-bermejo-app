package com.red_escuela.backend.analytics.usecase.attendancerisk;

import com.red_escuela.backend.analytics.dto.AttendanceRiskCountResponse;
import com.red_escuela.backend.analytics.specialist.AttendanceRiskCounter;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CountAttendanceRiskService implements CountAttendanceRiskUseCase {

    private final AttendanceRiskCounter attendanceRiskCounter;

    public CountAttendanceRiskService(AttendanceRiskCounter attendanceRiskCounter) {
        this.attendanceRiskCounter = attendanceRiskCounter;
    }

    @Override
    public AttendanceRiskCountResponse count(CountAttendanceRiskCommand command) {
        return attendanceRiskCounter.count(command.programId(), command.termId(), command.status());
    }
}

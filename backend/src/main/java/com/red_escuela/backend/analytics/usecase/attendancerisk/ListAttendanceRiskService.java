package com.red_escuela.backend.analytics.usecase.attendancerisk;

import com.red_escuela.backend.analytics.dto.AttendanceRiskItemResponse;
import com.red_escuela.backend.analytics.specialist.AttendanceRiskLister;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListAttendanceRiskService implements ListAttendanceRiskUseCase {

    private final AttendanceRiskLister attendanceRiskLister;

    public ListAttendanceRiskService(AttendanceRiskLister attendanceRiskLister) {
        this.attendanceRiskLister = attendanceRiskLister;
    }

    @Override
    public PageResponse<AttendanceRiskItemResponse> list(ListAttendanceRiskCommand command) {
        return attendanceRiskLister.list(command.programId(), command.termId(), command.status(), command.query(), command.sort(),
                command.descending(), command.page(), command.size());
    }
}

package com.red_escuela.backend.analytics.specialist;

import com.red_escuela.backend.analytics.dto.AttendanceRiskCountResponse;
import com.red_escuela.backend.attendance.api.AttendanceRiskCountView;
import com.red_escuela.backend.attendance.api.AttendanceRiskReader;
import com.red_escuela.backend.attendance.api.AttendanceRiskScope;
import com.red_escuela.backend.attendance.api.AttendanceRiskStatus;
import org.springframework.stereotype.Service;

@Service
public class AttendanceRiskCounter {

    private final AttendanceRiskReader attendanceRiskReader;

    public AttendanceRiskCounter(AttendanceRiskReader attendanceRiskReader) {
        this.attendanceRiskReader = attendanceRiskReader;
    }

    public AttendanceRiskCountResponse count(Long programId, Long termId, AttendanceRiskStatus status) {
        AttendanceRiskCountView view = attendanceRiskReader.countProgramEnrollmentRisks(new AttendanceRiskScope(programId, termId, status));
        return new AttendanceRiskCountResponse(view.nearLimit(), view.free(), view.total());
    }
}

package com.red_escuela.backend.analytics.specialist;

import com.red_escuela.backend.analytics.dto.AttendanceRiskCountResponse;
import com.red_escuela.backend.attendance.api.AttendanceRiskCountView;
import com.red_escuela.backend.attendance.api.AttendanceRiskReader;
import com.red_escuela.backend.attendance.api.AttendanceRiskScopeResolver;
import com.red_escuela.backend.attendance.api.AttendanceRiskStatus;
import org.springframework.stereotype.Service;

@Service
public class AttendanceRiskCounter {

    private final AttendanceRiskReader attendanceRiskReader;
    private final AttendanceRiskScopeResolver attendanceRiskScopeResolver;

    public AttendanceRiskCounter(AttendanceRiskReader attendanceRiskReader, AttendanceRiskScopeResolver attendanceRiskScopeResolver) {
        this.attendanceRiskReader = attendanceRiskReader;
        this.attendanceRiskScopeResolver = attendanceRiskScopeResolver;
    }

    public AttendanceRiskCountResponse count(Long programId, Long termId, AttendanceRiskStatus status) {
        AttendanceRiskCountView view = attendanceRiskReader.countProgramEnrollmentRisks(attendanceRiskScopeResolver.scopeForCurrentUser(programId, termId, status));
        return new AttendanceRiskCountResponse(view.nearLimit(), view.free(), view.total());
    }
}

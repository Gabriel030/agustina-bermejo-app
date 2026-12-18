package com.red_escuela.backend.analytics.specialist;

import com.red_escuela.backend.analytics.dto.AttendanceRiskItemResponse;
import com.red_escuela.backend.attendance.api.AttendanceRiskPageView;
import com.red_escuela.backend.attendance.api.AttendanceRiskReader;
import com.red_escuela.backend.attendance.api.AttendanceRiskRowView;
import com.red_escuela.backend.attendance.api.AttendanceRiskScopeResolver;
import com.red_escuela.backend.attendance.api.AttendanceRiskSort;
import com.red_escuela.backend.attendance.api.AttendanceRiskStatus;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.stereotype.Service;

@Service
public class AttendanceRiskLister {

    private final AttendanceRiskReader attendanceRiskReader;
    private final AttendanceRiskScopeResolver attendanceRiskScopeResolver;

    public AttendanceRiskLister(AttendanceRiskReader attendanceRiskReader, AttendanceRiskScopeResolver attendanceRiskScopeResolver) {
        this.attendanceRiskReader = attendanceRiskReader;
        this.attendanceRiskScopeResolver = attendanceRiskScopeResolver;
    }

    public PageResponse<AttendanceRiskItemResponse> list(Long programId, Long termId, AttendanceRiskStatus status, String query,
                                                         AttendanceRiskSort sort, boolean descending, int page, int size) {
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), AttendanceRiskReader.MAX_PAGE_SIZE);
        AttendanceRiskPageView view = attendanceRiskReader.readProgramEnrollmentRiskPage(
                attendanceRiskScopeResolver.scopeForCurrentUser(programId, termId, status), query, sort, descending, boundedPage,
                boundedSize);
        return new PageResponse<>(view.rows().stream().map(this::toResponse).toList(), boundedPage, boundedSize,
                view.totalElements());
    }

    private AttendanceRiskItemResponse toResponse(AttendanceRiskRowView row) {
        return new AttendanceRiskItemResponse(row.enrollmentId(), row.studentId(), row.firstName(), row.lastName(),
                row.documentNumber(), row.programId(), row.programName(), row.subjectName(), row.sectionName(),
                row.risk().name(), row.standing().absencePercent(), row.standing().maxAbsencePercent(),
                row.standing().classesHeld(), row.standing().countableAbsences(), row.standing().remainingAbsences(),
                row.lastClassDate());
    }
}

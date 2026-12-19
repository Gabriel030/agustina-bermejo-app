package com.red_escuela.backend.attendance.api;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Component
@Transactional(readOnly = true)
public class AttendanceRiskStudentFinder {

    private final AttendanceRiskReader attendanceRiskReader;

    public AttendanceRiskStudentFinder(AttendanceRiskReader attendanceRiskReader) {
        this.attendanceRiskReader = attendanceRiskReader;
    }

    public Set<Long> findStudentIdsAtRisk(Long programId, Long termId) {
        AttendanceRiskScope scope = new AttendanceRiskScope(programId, termId);
        Set<Long> studentIds = new HashSet<>();
        int page = 0;
        long total;
        do {
            AttendanceRiskPageView view = attendanceRiskReader.readProgramEnrollmentRiskPage(scope, page, AttendanceRiskReader.MAX_PAGE_SIZE);
            view.rows().forEach(row -> studentIds.add(row.studentId()));
            total = view.totalElements();
            page++;
        } while ((long) page * AttendanceRiskReader.MAX_PAGE_SIZE < total);
        return studentIds;
    }
}

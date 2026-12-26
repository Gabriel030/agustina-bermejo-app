package com.red_escuela.backend.reports.specialist;

import com.red_escuela.backend.attendance.api.AttendanceStandingFinder;
import com.red_escuela.backend.attendance.api.AttendanceStandingView;
import com.red_escuela.backend.enrollment.api.StudentRosterRowView;
import com.red_escuela.backend.reports.domain.StudentCondition;
import com.red_escuela.backend.reports.domain.StudentRosterEntry;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class StudentConditionResolver {

    private final AttendanceStandingFinder attendanceStandingFinder;

    public StudentConditionResolver(AttendanceStandingFinder attendanceStandingFinder) {
        this.attendanceStandingFinder = attendanceStandingFinder;
    }

    public List<StudentRosterEntry> entriesOf(List<StudentRosterRowView> rows) {
        List<Long> activeSectionEnrollmentIds = rows.stream()
                .flatMap(row -> row.activeSectionEnrollmentIds().stream())
                .toList();
        Map<Long, AttendanceStandingView> standings = attendanceStandingFinder
                .ofProgramSectionEnrollments(activeSectionEnrollmentIds);
        return rows.stream()
                .map(row -> new StudentRosterEntry(row, StudentCondition.of(row.paused(), hasFreeSection(row, standings))))
                .toList();
    }

    private boolean hasFreeSection(StudentRosterRowView row, Map<Long, AttendanceStandingView> standings) {
        return row.activeSectionEnrollmentIds().stream()
                .map(standings::get)
                .anyMatch(standing -> standing != null && standing.free());
    }
}

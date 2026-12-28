package com.red_escuela.backend.attendance.api;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Component
@Transactional(readOnly = true)
public class AttendanceStandingFinder {

    private final AttendanceStandingReader attendanceStandingReader;

    public AttendanceStandingFinder(AttendanceStandingReader attendanceStandingReader) {
        this.attendanceStandingReader = attendanceStandingReader;
    }

    public AttendanceStandingView ofProgramSectionEnrollment(Long subjectSectionEnrollmentId) {
        return toView(attendanceStandingReader.readProgramEnrollmentStanding(subjectSectionEnrollmentId));
    }

    public Map<Long, AttendanceStandingView> ofProgramSectionEnrollments(Collection<Long> subjectSectionEnrollmentIds) {
        Map<Long, AttendanceStandingView> views = new HashMap<>();
        attendanceStandingReader.readProgramEnrollmentStandings(subjectSectionEnrollmentIds)
                .forEach((id, standing) -> views.put(id, toView(standing)));
        return views;
    }

    public AttendanceStandingView ofCourseSectionEnrollment(Long courseSectionEnrollmentId) {
        return toView(attendanceStandingReader.readCourseEnrollmentStanding(courseSectionEnrollmentId));
    }

    private AttendanceStandingView toView(AttendanceStanding standing) {
        return new AttendanceStandingView(standing.calculable(), standing.exceedsAbsenceLimit());
    }
}

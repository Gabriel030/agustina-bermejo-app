package com.red_escuela.backend.attendance.api;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Component
@Transactional(readOnly = true)
public class ControlledPresenceFinder {

    private final AttendanceStandingReader attendanceStandingReader;

    public ControlledPresenceFinder(AttendanceStandingReader attendanceStandingReader) {
        this.attendanceStandingReader = attendanceStandingReader;
    }

    public Map<Long, ControlledPresenceView> ofProgramSectionEnrollments(Collection<Long> sectionEnrollmentIds) {
        return controlledOnly(attendanceStandingReader.readProgramEnrollmentStandings(sectionEnrollmentIds));
    }

    public Map<Long, ControlledPresenceView> ofCourseSectionEnrollments(Collection<Long> sectionEnrollmentIds) {
        return controlledOnly(attendanceStandingReader.readCourseEnrollmentStandings(sectionEnrollmentIds));
    }

    private Map<Long, ControlledPresenceView> controlledOnly(Map<Long, AttendanceStanding> standings) {
        Map<Long, ControlledPresenceView> controlled = new HashMap<>();
        standings.forEach((sectionEnrollmentId, standing) -> {
            if (standing.calculable()) {
                controlled.put(sectionEnrollmentId, new ControlledPresenceView(standing.classesHeld(), standing.presentClasses()));
            }
        });
        return controlled;
    }
}

package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.attendance.domain.CoveringSectionKind;
import com.red_escuela.backend.attendance.dto.AttendanceEntry;
import com.red_escuela.backend.attendance.dto.AttendanceResponse;
import com.red_escuela.backend.attendance.dto.CoveringAttendanceRequest;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.events.AttendanceStatusChangedEvent;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.identity.entity.Person;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CoveringAttendanceLoadTransaction {

    private final CoveringClassDateGuard classDateGuard;
    private final CoveringAttendanceAccess coveringAccess;
    private final SectionAttendanceRecorder attendanceRecorder;
    private final ClassSessionUpserter classSessionUpserter;
    private final AttendanceSectionAccessChecker sectionAccess;
    private final SectionEnrollmentFinder sectionEnrollmentFinder;
    private final AttendanceActorResolver actorResolver;
    private final ApplicationEventPublisher eventPublisher;

    public CoveringAttendanceLoadTransaction(CoveringClassDateGuard classDateGuard,
                                             CoveringAttendanceAccess coveringAccess,
                                             SectionAttendanceRecorder attendanceRecorder,
                                             ClassSessionUpserter classSessionUpserter,
                                             AttendanceSectionAccessChecker sectionAccess,
                                             SectionEnrollmentFinder sectionEnrollmentFinder,
                                             AttendanceActorResolver actorResolver,
                                             ApplicationEventPublisher eventPublisher) {
        this.classDateGuard = classDateGuard;
        this.coveringAccess = coveringAccess;
        this.attendanceRecorder = attendanceRecorder;
        this.classSessionUpserter = classSessionUpserter;
        this.sectionAccess = sectionAccess;
        this.sectionEnrollmentFinder = sectionEnrollmentFinder;
        this.actorResolver = actorResolver;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public List<AttendanceResponse> load(CoveringSectionKind kind, Long sectionId, CoveringAttendanceRequest request) {
        classDateGuard.requireCoverableClass(kind, sectionId, request.classDate());
        coveringAccess.requireAllowed(kind, sectionId, request.classDate());
        Map<Long, AttendanceEntry> entries = new LinkedHashMap<>();
        request.entries().forEach(entry -> entries.put(entry.enrollmentId(), entry));
        Person recorder = actorResolver.currentActor();
        List<Attendance> processed = new ArrayList<>();
        if (kind == CoveringSectionKind.PROGRAM) {
            sectionEnrollmentFinder.requireActiveInProgramSection(sectionId, entries.keySet());
            entries.forEach((enrollmentId, entry) -> processed.add(attendanceRecorder.recordProgramAttendanceByStaff(
                    enrollmentId, request.classDate(), entry.status(), recorder)));
            classSessionUpserter.upsertHeldForProgramSectionByStaff(sectionAccess.findProgramSection(sectionId),
                    request.classDate(), recorder, null, null);
        } else {
            sectionEnrollmentFinder.requireActiveInCourseSection(sectionId, entries.keySet());
            entries.forEach((enrollmentId, entry) -> processed.add(attendanceRecorder.recordCourseAttendanceByStaff(
                    enrollmentId, request.classDate(), entry.status(), recorder)));
            classSessionUpserter.upsertHeldForCourseSectionByStaff(sectionAccess.findCourseSection(sectionId),
                    request.classDate(), recorder, null, null);
        }
        processed.forEach(saved -> eventPublisher.publishEvent(AttendanceStatusChangedEvent.of(saved)));
        return processed.stream().map(AttendanceResponse::from).toList();
    }
}

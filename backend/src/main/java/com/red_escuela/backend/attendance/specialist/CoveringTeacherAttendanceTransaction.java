package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.attendance.domain.CoveringSectionKind;
import com.red_escuela.backend.attendance.domain.TeacherAttendanceStatus;
import com.red_escuela.backend.attendance.dto.TeacherAttendanceResponse;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.entity.ClassSession;
import com.red_escuela.backend.attendance.exception.CoveringAttendanceNotAllowedException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CoveringTeacherAttendanceTransaction {

    private final CoveringClassDateGuard classDateGuard;
    private final CoveringAttendanceAccess coveringAccess;
    private final ClassSessionUpserter classSessionUpserter;
    private final AttendanceSectionAccessChecker sectionAccess;
    private final AttendanceActorResolver actorResolver;
    private final TeacherAttendanceRecorder teacherAttendanceRecorder;

    public CoveringTeacherAttendanceTransaction(CoveringClassDateGuard classDateGuard,
                                                CoveringAttendanceAccess coveringAccess,
                                                ClassSessionUpserter classSessionUpserter,
                                                AttendanceSectionAccessChecker sectionAccess,
                                                AttendanceActorResolver actorResolver,
                                                TeacherAttendanceRecorder teacherAttendanceRecorder) {
        this.classDateGuard = classDateGuard;
        this.coveringAccess = coveringAccess;
        this.classSessionUpserter = classSessionUpserter;
        this.sectionAccess = sectionAccess;
        this.actorResolver = actorResolver;
        this.teacherAttendanceRecorder = teacherAttendanceRecorder;
    }

    @Transactional
    public TeacherAttendanceResponse record(CoveringSectionKind kind, Long sectionId, LocalDate classDate, Long instructorId,
                                            TeacherAttendanceStatus status, LocalTime arrivalTime, String reason) {
        classDateGuard.requireCoverableClass(kind, sectionId, classDate);
        if (coveringAccess.attendanceOf(kind, sectionId, classDate).stream().map(Attendance::getRecordedBy)
                .anyMatch(Objects::nonNull)) {
            throw new CoveringAttendanceNotAllowedException("El docente ya tomó la asistencia de esta clase");
        }
        ClassSession session = switch (kind) {
            case PROGRAM -> classSessionUpserter.scheduleForProgramSection(
                    sectionAccess.findProgramSection(sectionId), classDate, actorResolver.currentActor());
            case COURSE -> classSessionUpserter.scheduleForCourseSection(
                    sectionAccess.findCourseSection(sectionId), classDate, actorResolver.currentActor());
        };
        return teacherAttendanceRecorder.record(session.getId(), instructorId, status, arrivalTime, reason);
    }
}

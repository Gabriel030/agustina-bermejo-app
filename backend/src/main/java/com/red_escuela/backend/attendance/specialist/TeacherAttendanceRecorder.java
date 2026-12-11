package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.academicstructure.api.SectionTeachingFinder;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.attendance.dto.TeacherAttendanceResponse;
import com.red_escuela.backend.attendance.entity.ClassSession;
import com.red_escuela.backend.attendance.entity.ClassSessionStatus;
import com.red_escuela.backend.attendance.entity.TeacherAttendance;
import com.red_escuela.backend.attendance.domain.TeacherAttendanceStatus;
import com.red_escuela.backend.attendance.exception.ClassSessionCanceledException;
import com.red_escuela.backend.attendance.exception.ClassSessionNotFoundException;
import com.red_escuela.backend.attendance.policy.TeacherAttendanceNotes;
import com.red_escuela.backend.attendance.repository.ClassSessionRepository;
import com.red_escuela.backend.attendance.repository.TeacherAttendanceRepository;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Service
public class TeacherAttendanceRecorder {

    private final ClassSessionRepository classSessionRepository;
    private final TeacherAttendanceRepository teacherAttendanceRepository;
    private final SectionTeachingFinder sectionTeachingFinder;
    private final AttendanceSectionAccessChecker sectionAccess;
    private final AttendanceActorResolver actorResolver;
    private final TeacherAttendanceNotes notes = new TeacherAttendanceNotes();

    public TeacherAttendanceRecorder(ClassSessionRepository classSessionRepository,
                                     TeacherAttendanceRepository teacherAttendanceRepository,
                                     SectionTeachingFinder sectionTeachingFinder,
                                     AttendanceSectionAccessChecker sectionAccess,
                                     AttendanceActorResolver actorResolver) {
        this.classSessionRepository = classSessionRepository;
        this.teacherAttendanceRepository = teacherAttendanceRepository;
        this.sectionTeachingFinder = sectionTeachingFinder;
        this.sectionAccess = sectionAccess;
        this.actorResolver = actorResolver;
    }

    @Transactional
    public TeacherAttendanceResponse record(Long classSessionId, Long instructorId, TeacherAttendanceStatus status,
                                            LocalTime arrivalTime, String justificationReason) {
        String reason = notes.normalizedReason(status, justificationReason);
        ClassSession session = classSessionRepository.findById(classSessionId)
                .orElseThrow(() -> new ClassSessionNotFoundException(classSessionId));
        if (session.getStatus() == ClassSessionStatus.CANCELED) {
            throw new ClassSessionCanceledException(session.getClassDate());
        }
        requireTeaches(session, instructorId);
        LocalDateTime now = ApplicationTime.now();
        TeacherAttendance attendance = teacherAttendanceRepository
                .findByClassSessionIdAndInstructorId(classSessionId, instructorId)
                .orElseGet(() -> newRecord(session, instructorId, now));
        attendance.setStatus(status);
        attendance.setArrivalTime(status == TeacherAttendanceStatus.LATE ? arrivalTime : null);
        attendance.setJustificationReason(reason);
        attendance.setRecordedBy(actorResolver.currentActor());
        attendance.setUpdatedAt(now);
        return TeacherAttendanceResponse.from(teacherAttendanceRepository.save(attendance));
    }

    private TeacherAttendance newRecord(ClassSession session, Long instructorId, LocalDateTime now) {
        TeacherAttendance attendance = new TeacherAttendance();
        attendance.setClassSession(session);
        attendance.setInstructor(sectionAccess.resolveInstructor(instructorId));
        attendance.setRecordedAt(now);
        return attendance;
    }

    private void requireTeaches(ClassSession session, Long instructorId) {
        if (session.getSubjectSection() != null) {
            sectionTeachingFinder.requireTeaches(SectionKind.PROGRAM, session.getSubjectSection().getId(), instructorId);
        } else {
            sectionTeachingFinder.requireTeaches(SectionKind.COURSE, session.getCourseSubjectSection().getId(), instructorId);
        }
    }
}

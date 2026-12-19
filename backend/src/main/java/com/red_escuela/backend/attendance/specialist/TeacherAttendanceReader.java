package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.academicstructure.api.SectionTeachingFinder;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.exception.NotOwnSectionException;
import com.red_escuela.backend.attendance.dto.TeacherAttendanceReportResponse;
import com.red_escuela.backend.attendance.dto.TeacherAttendanceResponse;
import com.red_escuela.backend.attendance.entity.ClassSession;
import com.red_escuela.backend.attendance.entity.TeacherAttendance;
import com.red_escuela.backend.attendance.exception.ClassSessionNotFoundException;
import com.red_escuela.backend.attendance.exception.InvalidTeacherReportPeriodException;
import com.red_escuela.backend.attendance.exception.TeacherReportInstructorRequiredException;
import com.red_escuela.backend.attendance.policy.TeacherAttendanceSummaryCalculator;
import com.red_escuela.backend.attendance.repository.ClassSessionRepository;
import com.red_escuela.backend.attendance.repository.TeacherAttendanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

@Service
public class TeacherAttendanceReader {

    private final ClassSessionRepository classSessionRepository;
    private final TeacherAttendanceRepository teacherAttendanceRepository;
    private final SectionTeachingFinder sectionTeachingFinder;
    private final TeacherAttendanceSummaryCalculator summaryCalculator = new TeacherAttendanceSummaryCalculator();

    public TeacherAttendanceReader(ClassSessionRepository classSessionRepository,
                                   TeacherAttendanceRepository teacherAttendanceRepository,
                                   SectionTeachingFinder sectionTeachingFinder) {
        this.classSessionRepository = classSessionRepository;
        this.teacherAttendanceRepository = teacherAttendanceRepository;
        this.sectionTeachingFinder = sectionTeachingFinder;
    }

    @Transactional(readOnly = true)
    public List<TeacherAttendanceResponse> listOfClassSession(Long classSessionId, Long instructorIdIfDocente) {
        ClassSession session = classSessionRepository.findById(classSessionId)
                .orElseThrow(() -> new ClassSessionNotFoundException(classSessionId));
        if (instructorIdIfDocente != null) {
            requireTeaches(session, instructorIdIfDocente);
        }
        return teacherAttendanceRepository.findByClassSessionIdOrderByIdAsc(classSessionId).stream()
                .filter(attendance -> instructorIdIfDocente == null
                        || attendance.getInstructor().getId().equals(instructorIdIfDocente))
                .map(TeacherAttendanceResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TeacherAttendanceReportResponse report(Long requestedInstructorId, Long instructorIdIfDocente,
                                                  LocalDate from, LocalDate to) {
        if (requestedInstructorId == null) {
            throw new TeacherReportInstructorRequiredException();
        }
        if (from.isAfter(to)) {
            throw new InvalidTeacherReportPeriodException();
        }
        if (instructorIdIfDocente != null && !instructorIdIfDocente.equals(requestedInstructorId)) {
            throw new NotOwnSectionException(instructorIdIfDocente, requestedInstructorId);
        }
        List<TeacherAttendanceSummaryCalculator.Slot> slots = teacherAttendanceRepository
                .findForReport(requestedInstructorId, from, to).stream()
                .map(attendance -> new TeacherAttendanceSummaryCalculator.Slot(attendance.getStatus(), minutesOf(attendance)))
                .toList();
        TeacherAttendanceSummaryCalculator.Summary summary = summaryCalculator.summarize(slots);
        return new TeacherAttendanceReportResponse(requestedInstructorId, from, to, summary.recordedClasses(),
                summary.classesWithoutSchedule(), summary.presentHours(), summary.lateHours(), summary.absentHours(),
                summary.justifiedHours(), summary.scheduledHours(), summary.attendancePercent(), summary.punctualityPercent());
    }

    private Long minutesOf(TeacherAttendance attendance) {
        ClassSession session = attendance.getClassSession();
        if (session.getStartTime() == null || session.getEndTime() == null
                || !session.getEndTime().isAfter(session.getStartTime())) {
            return null;
        }
        return Duration.between(session.getStartTime(), session.getEndTime()).toMinutes();
    }

    private void requireTeaches(ClassSession session, Long instructorId) {
        if (session.getSubjectSection() != null) {
            sectionTeachingFinder.requireTeaches(SectionKind.PROGRAM, session.getSubjectSection().getId(), instructorId);
        } else {
            sectionTeachingFinder.requireTeaches(SectionKind.COURSE, session.getCourseSubjectSection().getId(), instructorId);
        }
    }
}

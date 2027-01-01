package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.attendance.policy.AttendanceSameDayCorrectionPolicy;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.attendance.entity.AttendanceCorrection;
import com.red_escuela.backend.attendance.repository.AttendanceCorrectionRepository;
import com.red_escuela.backend.attendance.repository.AttendanceRepository;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class SectionAttendanceRecorder {

    private final AttendanceRepository attendanceRepository;
    private final SectionEnrollmentFinder sectionEnrollmentFinder;
    private final AttendanceSameDayCorrectionPolicy sameDayCorrectionPolicy = new AttendanceSameDayCorrectionPolicy();
    private final AttendanceCorrectionRepository correctionRepository;
    private final Clock clock;

    public SectionAttendanceRecorder(AttendanceRepository attendanceRepository,
                                     SectionEnrollmentFinder sectionEnrollmentFinder,
                                     AttendanceCorrectionRepository correctionRepository,
                                     Clock clock) {
        this.attendanceRepository = attendanceRepository;
        this.sectionEnrollmentFinder = sectionEnrollmentFinder;
        this.correctionRepository = correctionRepository;
        this.clock = clock;
    }

    public Attendance recordProgramAttendance(Long enrollmentId, LocalDate classDate,
                                              AttendanceStatus status, Instructor recordedBy) {
        sectionEnrollmentFinder.lockProgramEnrollment(enrollmentId);
        var enrollment = sectionEnrollmentFinder.findProgramEnrollment(enrollmentId);
        Attendance attendance = attendanceRepository
                .findByProgramSubjectSectionEnrollmentIdAndClassDate(enrollmentId, classDate)
                .orElseGet(Attendance::new);
        attendance.setProgramSubjectSectionEnrollment(enrollment);
        attendance.setClassDate(classDate);
        return saveRecordingOrCorrection(attendance, status, recordedBy);
    }

    public Attendance recordCourseAttendance(Long enrollmentId, LocalDate classDate,
                                             AttendanceStatus status, Instructor recordedBy) {
        sectionEnrollmentFinder.lockCourseEnrollment(enrollmentId);
        var enrollment = sectionEnrollmentFinder.findCourseEnrollment(enrollmentId);
        Attendance attendance = attendanceRepository
                .findByCourseSubjectSectionEnrollmentIdAndClassDate(enrollmentId, classDate)
                .orElseGet(Attendance::new);
        attendance.setCourseSubjectSectionEnrollment(enrollment);
        attendance.setClassDate(classDate);
        return saveRecordingOrCorrection(attendance, status, recordedBy);
    }

    public Attendance recordProgramAttendanceByStaff(Long enrollmentId, LocalDate classDate,
                                      AttendanceStatus status, Person recordedBy) {
        sectionEnrollmentFinder.lockProgramEnrollment(enrollmentId);
        var enrollment = sectionEnrollmentFinder.findProgramEnrollment(enrollmentId);
        Attendance attendance = attendanceRepository
                .findByProgramSubjectSectionEnrollmentIdAndClassDate(enrollmentId, classDate)
                .orElseGet(Attendance::new);
        attendance.setProgramSubjectSectionEnrollment(enrollment);
        attendance.setClassDate(classDate);
        return saveRecordingOrCorrection(attendance, status, recordedBy);
    }

    public Attendance recordCourseAttendanceByStaff(Long enrollmentId, LocalDate classDate,
                                      AttendanceStatus status, Person recordedBy) {
        sectionEnrollmentFinder.lockCourseEnrollment(enrollmentId);
        var enrollment = sectionEnrollmentFinder.findCourseEnrollment(enrollmentId);
        Attendance attendance = attendanceRepository
                .findByCourseSubjectSectionEnrollmentIdAndClassDate(enrollmentId, classDate)
                .orElseGet(Attendance::new);
        attendance.setCourseSubjectSectionEnrollment(enrollment);
        attendance.setClassDate(classDate);
        return saveRecordingOrCorrection(attendance, status, recordedBy);
    }

    private Attendance saveRecordingOrCorrection(Attendance attendance, AttendanceStatus status, Person recordedBy) {
        boolean isSameDayCorrection = attendance.getStatus() != null
                && attendance.getStatus() != status
                && sameDayCorrectionPolicy.allowsCorrection(attendance, recordedBy, LocalDate.now(clock));
        if (!isSameDayCorrection) {
            attendance.setRecordedByPerson(recordedBy);
            attendance.record(status);
            return attendanceRepository.save(attendance);
        }
        AttendanceStatus previous = attendance.correct(status);
        Attendance saved = attendanceRepository.save(attendance);
        AttendanceCorrection correction = correctionOf(saved, previous, status);
        correction.setCorrectedByPerson(recordedBy);
        correctionRepository.save(correction);
        return saved;
    }

    private Attendance saveRecordingOrCorrection(Attendance attendance, AttendanceStatus status, Instructor recordedBy) {
        boolean isSameDayCorrection = attendance.getStatus() != null
                && attendance.getStatus() != status
                && sameDayCorrectionPolicy.allowsCorrection(attendance, recordedBy, LocalDate.now(clock));
        if (!isSameDayCorrection) {
            attendance.setRecordedBy(recordedBy);
            attendance.setRecordedByPerson(null);
            attendance.record(status);
            return attendanceRepository.save(attendance);
        }
        AttendanceStatus previous = attendance.correct(status);
        Attendance saved = attendanceRepository.save(attendance);
        registerCorrection(saved, previous, status, recordedBy);
        return saved;
    }

    private void registerCorrection(Attendance attendance, AttendanceStatus previous,
                                    AttendanceStatus corrected, Instructor correctedBy) {
        AttendanceCorrection correction = correctionOf(attendance, previous, corrected);
        correction.setCorrectedBy(correctedBy);
        correctionRepository.save(correction);
    }

    private AttendanceCorrection correctionOf(Attendance attendance, AttendanceStatus previous,
                                              AttendanceStatus corrected) {
        AttendanceCorrection correction = new AttendanceCorrection();
        correction.setAttendance(attendance);
        correction.setPreviousStatus(previous);
        correction.setCorrectedStatus(corrected);
        correction.setCorrectedAt(LocalDateTime.now(clock));
        return correction;
    }
}

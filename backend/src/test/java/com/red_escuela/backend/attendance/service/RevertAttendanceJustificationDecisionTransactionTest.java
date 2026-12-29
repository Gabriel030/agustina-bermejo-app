package com.red_escuela.backend.attendance.service;

import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.attendance.entity.AbsenceType;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.attendance.exception.AttendanceDecisionRevertWindowExpiredException;
import com.red_escuela.backend.attendance.exception.AttendanceJustificationNotDecidedException;
import com.red_escuela.backend.attendance.repository.AttendanceRepository;
import com.red_escuela.backend.attendance.specialist.AttendanceFinder;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RevertAttendanceJustificationDecisionTransactionTest {

    @Mock
    private AttendanceRepository attendanceRepository;
    @Mock
    private AttendanceFinder attendanceFinder;
    @Mock
    private AuditTrail auditTrail;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private RevertAttendanceJustificationDecisionTransaction transaction;
    private Attendance attendance;

    @BeforeEach
    void setUp() {
        transaction = new RevertAttendanceJustificationDecisionTransaction(
                attendanceRepository, attendanceFinder, auditTrail, eventPublisher);
        Student student = new Student();
        student.setId(3L);
        Person person = new Person();
        person.setId(4L);
        student.setPerson(person);
        SubjectSectionEnrollment enrollment = new SubjectSectionEnrollment();
        enrollment.setStudent(student);
        attendance = new Attendance();
        attendance.setId(9L);
        attendance.setProgramSubjectSectionEnrollment(enrollment);
        attendance.setClassDate(LocalDate.of(2026, 4, 6));
        Subject subject = new Subject();
        subject.setName("Matematica");
        SubjectSection section = new SubjectSection();
        section.setSubject(subject);
        enrollment.setSubjectSection(section);
        when(attendanceFinder.findOrThrow(9L)).thenReturn(attendance);
    }

    @Test
    void revertingAnApprovalReturnsTheJustificationToPending() {
        attendance.setStatus(AttendanceStatus.JUSTIFIED);
        attendance.setJustificationReason("Fiebre");
        attendance.setJustifiedAt(ApplicationTime.now().minusDays(7));
        when(attendanceRepository.save(attendance)).thenReturn(attendance);

        transaction.revert(9L, "Error");

        assertThat(attendance.getStatus()).isEqualTo(AttendanceStatus.JUSTIFICATION_PENDING);
        assertThat(attendance.getJustifiedAt()).isNull();
        verify(auditTrail).record(any());
    }

    @Test
    void revertingARejectionClearsTheRejection() {
        attendance.setStatus(AttendanceStatus.ABSENT);
        attendance.setJustificationRejectedAt(ApplicationTime.now());
        attendance.setJustificationRejectionReason("Ilegible");
        when(attendanceRepository.save(attendance)).thenReturn(attendance);

        transaction.revert(9L, "Error");

        assertThat(attendance.getStatus()).isEqualTo(AttendanceStatus.JUSTIFICATION_PENDING);
        assertThat(attendance.getJustificationRejectionReason()).isNull();
    }

    @Test
    void expiredWindowIsRejected() {
        attendance.setStatus(AttendanceStatus.ABSENT);
        attendance.setJustificationRejectedAt(ApplicationTime.now().minusDays(8));

        assertThatThrownBy(() -> transaction.revert(9L, "Error"))
                .isInstanceOf(AttendanceDecisionRevertWindowExpiredException.class);
        verifyNoInteractions(auditTrail, eventPublisher);
    }

    @Test
    void absenceWithoutDecisionIsRejected() {
        attendance.setStatus(AttendanceStatus.ABSENT);

        assertThatThrownBy(() -> transaction.revert(9L, "Error"))
                .isInstanceOf(AttendanceJustificationNotDecidedException.class);
        verifyNoInteractions(auditTrail, eventPublisher);
    }

    @Test
    void revertingAnApprovalRestoresTheAbsenceType() {
        AbsenceType halfAbsence = new AbsenceType();
        attendance.setStatus(AttendanceStatus.JUSTIFICATION_PENDING);
        attendance.setAbsenceType(halfAbsence);
        attendance.justify();
        attendance.setAbsenceType(null);
        attendance.setJustificationReason("Fiebre");
        attendance.setJustifiedAt(ApplicationTime.now());
        when(attendanceRepository.save(attendance)).thenReturn(attendance);

        transaction.revert(9L, "Error");

        assertThat(attendance.getAbsenceType()).isSameAs(halfAbsence);
    }

    @Test
    void revertingAStaffJustificationReturnsToAbsent() {
        attendance.setStatus(AttendanceStatus.ABSENT);
        attendance.justify();
        attendance.setJustificationRecordedByStaff(true);
        attendance.setJustificationReason("Turno");
        attendance.setJustifiedAt(ApplicationTime.now());
        when(attendanceRepository.save(attendance)).thenReturn(attendance);

        transaction.revert(9L, "Error");

        assertThat(attendance.getStatus()).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(attendance.getJustificationReason()).isNull();
    }
}

package com.red_escuela.backend.attendance.usecase.cover;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.SubjectSectionInstructor;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.exception.NotOwnSectionException;
import com.red_escuela.backend.academicstructure.exception.SectionNotFoundException;
import com.red_escuela.backend.attendance.domain.CoveringAccess;
import com.red_escuela.backend.attendance.domain.CoveringSectionKind;
import com.red_escuela.backend.attendance.domain.TeacherAttendanceStatus;
import com.red_escuela.backend.attendance.dto.AttendanceEntry;
import com.red_escuela.backend.attendance.dto.AttendanceHistoryResponse;
import com.red_escuela.backend.attendance.dto.AttendanceResponse;
import com.red_escuela.backend.attendance.dto.CargarAsistenciaRequest;
import com.red_escuela.backend.attendance.dto.CoveringAttendanceRequest;
import com.red_escuela.backend.attendance.dto.CoveringAttendanceResponse;
import com.red_escuela.backend.attendance.dto.CreateAttendanceChangeRequestRequest;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.entity.AttendanceChangeRequest;
import com.red_escuela.backend.attendance.entity.AttendanceChangeRequestStatus;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.attendance.entity.ClassSessionStatus;
import com.red_escuela.backend.attendance.exception.AttendanceNotFoundException;
import com.red_escuela.backend.attendance.exception.CannotJustifyException;
import com.red_escuela.backend.attendance.exception.ClassSessionAlreadyCanceledException;
import com.red_escuela.backend.attendance.exception.ClassSessionCanceledException;
import com.red_escuela.backend.attendance.exception.CoveringAttendanceNotAllowedException;
import com.red_escuela.backend.attendance.exception.InvalidAttendanceChangeRequestStateException;
import com.red_escuela.backend.attendance.exception.SectionNotAssignedException;
import com.red_escuela.backend.attendance.repository.AttendanceRepository;
import com.red_escuela.backend.attendance.repository.ClassSessionRepository;
import com.red_escuela.backend.attendance.usecase.changerequest.RejectAttendanceChangeRequestCommand;
import com.red_escuela.backend.attendance.usecase.changerequest.RejectAttendanceChangeRequestUseCase;
import com.red_escuela.backend.attendance.usecase.changerequest.RequestAttendanceChangeCommand;
import com.red_escuela.backend.attendance.usecase.changerequest.RequestAttendanceChangeUseCase;
import com.red_escuela.backend.attendance.usecase.record.LoadProgramSectionAttendanceCommand;
import com.red_escuela.backend.attendance.usecase.record.LoadProgramSectionAttendanceUseCase;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.exception.SectionEnrollmentNotFoundException;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.time.MutableClock;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CoveringAttendanceIT extends AbstractIntegrationTest {

    private static final LocalDate CLASS_DAY = LocalDate.of(2025, 9, 15);

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private GetCoveringAttendanceUseCase getCovering;
    @Autowired
    private RecordCoveringTeacherAttendanceUseCase recordTeacher;
    @Autowired
    private LoadCoveringAttendanceUseCase loadCovering;
    @Autowired
    private LoadProgramSectionAttendanceUseCase loadAsTeacher;
    @Autowired
    private AttendanceRepository attendanceRepository;

    private CycleTestFixtures fixtures;
    private SubjectSection section;
    private Instructor owner;
    private SubjectSectionEnrollment enrollment;

    @BeforeEach
    void seedOwnedSectionWithOneStudent() {
        MutableClock.INSTANCE.setDate(CLASS_DAY);
        fixtures = new CycleTestFixtures(entityManager);
        Term term = fixtures.term(CLASS_DAY.getYear());
        var cycle = fixtures.programCycle(fixtures.program(), term, AcademicOfferingCycleStatus.APPROVED);
        section = fixtures.section(fixtures.subject(), term, com.red_escuela.backend.shared.domain.StatusType.ACTIVE, cycle);
        owner = fixtures.instructor();
        SubjectSectionInstructor assignment = new SubjectSectionInstructor();
        assignment.setSection(section);
        assignment.setInstructor(owner);
        assignment.setRole(InstructorRole.LEAD);
        entityManager.persist(assignment);
        Institution institution = new Institution();
        institution.setName("Instituto de prueba");
        entityManager.persist(institution);
        Student student = new Student();
        student.setPerson(fixtures.person());
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        ProgramEnrollment programEnrollment = new ProgramEnrollment();
        programEnrollment.setStudent(student);
        programEnrollment.setProgram(fixtures.program());
        programEnrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
        programEnrollment.setEnrollmentDate(LocalDateTime.now());
        entityManager.persist(programEnrollment);
        enrollment = new SubjectSectionEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgramEnrollment(programEnrollment);
        enrollment.setSubjectSection(section);
        enrollment.setStatus(EnrollmentStatus.IN_PROGRESS);
        enrollment.setEnrolledAt(LocalDateTime.now());
        enrollment.setAttemptNumber(1);
        entityManager.persist(enrollment);
        entityManager.flush();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private Person actAs(boolean assigned) {
        Person staff = fixtures.person();
        entityManager.flush();
        if (assigned) {
            entityManager.createNativeQuery("insert into preceptor_assignment (person_id, subject_section_id, created_by) values (?1, ?2, ?1)")
                    .setParameter(1, staff.getId())
                    .setParameter(2, section.getId())
                    .executeUpdate();
        }
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(staff.getId().toString(), null));
        return staff;
    }

    private CoveringAttendanceResponse view() {
        return getCovering.execute(new GetCoveringAttendanceCommand(CoveringSectionKind.PROGRAM, section.getId(), CLASS_DAY));
    }

    private void markTeacher(TeacherAttendanceStatus status) {
        recordTeacher.execute(new RecordCoveringTeacherAttendanceCommand(
                CoveringSectionKind.PROGRAM, section.getId(), CLASS_DAY, owner.getId(), status, null, null));
    }

    private List<AttendanceResponse> cover(AttendanceStatus status) {
        return loadCovering.execute(new LoadCoveringAttendanceCommand(CoveringSectionKind.PROGRAM, section.getId(),
                new CoveringAttendanceRequest(CLASS_DAY, List.of(new AttendanceEntry(enrollment.getId(), status)))));
    }

    @Test
    void staffWithoutAssignmentCannotSeeTheSection() {
        actAs(false);

        assertThatThrownBy(this::view).isInstanceOf(SectionNotAssignedException.class);
    }

    @Test
    void attendanceIsRefusedWhileTheTeacherIsNotAbsent() {
        actAs(true);

        assertThat(view().access()).isEqualTo(CoveringAccess.TEACHER_NOT_ABSENT);
        assertThatThrownBy(() -> cover(AttendanceStatus.PRESENT)).isInstanceOf(CoveringAttendanceNotAllowedException.class);
    }

    @Test
    void attendanceTakenForAnAbsentTeacherRecordsWhoTookIt() {
        Person staff = actAs(true);
        markTeacher(TeacherAttendanceStatus.ABSENT);

        cover(AttendanceStatus.PRESENT);

        assertThat(view().access()).isEqualTo(CoveringAccess.ALLOWED);
        Attendance saved = attendanceRepository
                .findByProgramSubjectSectionEnrollmentIdAndClassDate(enrollment.getId(), CLASS_DAY).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(AttendanceStatus.PRESENT);
        assertThat(saved.wasRecordedBy(staff)).isTrue();
    }

    @Test
    void attendanceAlreadyTakenByTheTeacherIsReadOnly() {
        loadAsTeacher.load(new LoadProgramSectionAttendanceCommand(section.getId(), owner.getId(),
                new CargarAsistenciaRequest(CLASS_DAY, List.of(new AttendanceEntry(enrollment.getId(), AttendanceStatus.ABSENT)), null, null)));
        actAs(true);

        assertThat(view().access()).isEqualTo(CoveringAccess.TAKEN_BY_TEACHER);
        assertThatThrownBy(() -> cover(AttendanceStatus.PRESENT)).isInstanceOf(CoveringAttendanceNotAllowedException.class);
    }
}

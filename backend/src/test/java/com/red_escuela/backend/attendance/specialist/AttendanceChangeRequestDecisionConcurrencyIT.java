package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.entity.AttendanceChangeRequest;
import com.red_escuela.backend.attendance.entity.AttendanceChangeRequestStatus;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.attendance.usecase.changerequest.ApproveAttendanceChangeRequestUseCase;
import com.red_escuela.backend.attendance.usecase.changerequest.RejectAttendanceChangeRequestCommand;
import com.red_escuela.backend.attendance.usecase.changerequest.RejectAttendanceChangeRequestUseCase;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.ConcurrentRace;
import com.red_escuela.backend.config.ConcurrentRace.Outcome;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class AttendanceChangeRequestDecisionConcurrencyIT extends AbstractIntegrationTest {

    @Autowired
    private ApproveAttendanceChangeRequestUseCase approveChangeRequest;
    @Autowired
    private RejectAttendanceChangeRequestUseCase rejectChangeRequest;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private Long attendanceId;
    private Long requestId;
    private Long firstPreceptorId;
    private Long secondPreceptorId;

    @BeforeEach
    void persistAbsenceWithPendingChangeRequestAndTwoPreceptors() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            CycleTestFixtures fixtures = new CycleTestFixtures(entityManager);
            Term term = fixtures.term(2040 + (int) (System.nanoTime() % 50));
            var cycle = fixtures.programCycle(fixtures.program(), term, AcademicOfferingCycleStatus.APPROVED);
            SubjectSection section = fixtures.section(fixtures.subject(), term, StatusType.ACTIVE, cycle);
            Instructor instructor = fixtures.instructor();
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
            SubjectSectionEnrollment enrollment = new SubjectSectionEnrollment();
            enrollment.setStudent(student);
            enrollment.setProgramEnrollment(programEnrollment);
            enrollment.setSubjectSection(section);
            enrollment.setStatus(EnrollmentStatus.IN_PROGRESS);
            enrollment.setEnrolledAt(LocalDateTime.now());
            enrollment.setAttemptNumber(1);
            entityManager.persist(enrollment);
            Attendance attendance = new Attendance();
            attendance.setProgramSubjectSectionEnrollment(enrollment);
            attendance.setClassDate(LocalDate.now().minusDays(20));
            attendance.setStatus(AttendanceStatus.ABSENT);
            attendance.setRecordedBy(instructor);
            entityManager.persist(attendance);
            AttendanceChangeRequest request = new AttendanceChangeRequest();
            request.setAttendance(attendance);
            request.setRequestedBy(instructor);
            request.setPreviousStatus(AttendanceStatus.ABSENT);
            request.setRequestedStatus(AttendanceStatus.PRESENT);
            request.setReason("student arrived late and was marked absent");
            request.setStatus(AttendanceChangeRequestStatus.PENDING);
            entityManager.persist(request);
            Person first = fixtures.person();
            Person second = fixtures.person();
            entityManager.flush();
            for (Person preceptor : List.of(first, second)) {
                entityManager.createNativeQuery("insert into preceptor_assignment (person_id, subject_section_id, created_by) values (?1, ?2, ?1)")
                        .setParameter(1, preceptor.getId())
                        .setParameter(2, section.getId())
                        .executeUpdate();
            }
            attendanceId = attendance.getId();
            requestId = request.getId();
            firstPreceptorId = first.getId();
            secondPreceptorId = second.getId();
        });
    }

    @RepeatedTest(5)
    void anApprovalRacingARejectionOfTheSameChangeRequestLeavesOneConsistentDecision() throws Exception {
        Callable<Object> approval = ConcurrentRace.asActor(firstPreceptorId, () -> approveChangeRequest.approve(requestId));
        Callable<Object> rejection = ConcurrentRace.asActor(secondPreceptorId,
                () -> rejectChangeRequest.reject(new RejectAttendanceChangeRequestCommand(requestId, "no evidence")));

        List<Outcome<Object>> outcomes = ConcurrentRace.run(List.of(approval, rejection));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        String decision = jdbcTemplate.queryForObject("select status from attendance_change_request where id = ?", String.class, requestId);
        assertThat(decision).isIn("APPROVED", "REJECTED");
        assertThat(attendanceStatus()).isEqualTo("APPROVED".equals(decision) ? "PRESENT" : "ABSENT");
        assertThat(jdbcTemplate.queryForObject("select count(*) from attendance_change_request where id = ? and approved_by_id is not null",
                Integer.class, requestId)).isEqualTo(1);
    }

    @RepeatedTest(5)
    void twoPreceptorsApprovingTheSameChangeRequestLetOneWinAndAppliesTheStatusOnce() throws Exception {
        Callable<Object> first = ConcurrentRace.asActor(firstPreceptorId, () -> approveChangeRequest.approve(requestId));
        Callable<Object> second = ConcurrentRace.asActor(secondPreceptorId, () -> approveChangeRequest.approve(requestId));

        List<Outcome<Object>> outcomes = ConcurrentRace.run(List.of(first, second));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        assertThat(attendanceStatus()).isEqualTo("PRESENT");
        assertThat(jdbcTemplate.queryForObject("select status from attendance_change_request where id = ?", String.class, requestId))
                .isEqualTo("APPROVED");
        assertThat(jdbcTemplate.queryForObject("select approved_by_id from attendance_change_request where id = ?", Long.class, requestId))
                .isIn(firstPreceptorId, secondPreceptorId);
    }

    private String attendanceStatus() {
        return jdbcTemplate.queryForObject("select status from attendance where id = ?", String.class, attendanceId);
    }
}

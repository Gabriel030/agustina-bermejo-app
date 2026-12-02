package com.red_escuela.backend.graduation.usecase.request;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.ConcurrentRace;
import com.red_escuela.backend.config.TestSubjectCodes;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.graduation.entity.GraduationRequest;
import com.red_escuela.backend.graduation.entity.GraduationRequestStatus;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.TermFixtures;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class GraduationRequestConcurrencyIT extends AbstractIntegrationTest {

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private RequestGraduationUseCase requestGraduation;
    @Autowired
    private ApproveGraduationRequestUseCase approveGraduationRequest;

    private record Seed(Long programEnrollmentId, Long directorPersonId) {
    }

    private Person persistPerson(String dni) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Persona");
        person.setLastname(dni);
        person.setDni(dni);
        person.setUsername(dni);
        person.setEmail(dni + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);
        return person;
    }

    private Seed seedEnrollmentWithCompletedPlan(boolean withVerifiedRequest) {
        return transactionTemplate.execute(status -> {
            String suffix = String.valueOf(System.nanoTime());
            Institution institution = new Institution();
            institution.setName("Instituto concurrencia " + suffix);
            entityManager.persist(institution);
            Student student = new Student();
            student.setPerson(persistPerson("STU" + suffix));
            student.setInstitution(institution);
            student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
            entityManager.persist(student);
            Program program = new Program();
            program.setName("Carrera concurrencia " + suffix);
            program.setTotalYears(1);
            program.setTotalCreditsRequired(0);
            entityManager.persist(program);
            Subject subject = new Subject();
            subject.setCode(TestSubjectCodes.next());
            subject.setName("Materia aprobada " + suffix);
            entityManager.persist(subject);
            ProgramSubject programSubject = new ProgramSubject();
            programSubject.setProgram(program);
            programSubject.setPlan(com.red_escuela.backend.testsupport.TestCurriculumPlans.planOf(program));
            programSubject.setSubject(subject);
            programSubject.setCredits(0);
            programSubject.setCurricularYear(1);
            programSubject.setCurricularTerm(CurricularTerm.FIRST);
            programSubject.setStatus(StatusType.ACTIVE);
            entityManager.persist(programSubject);
            ProgramEnrollment enrollment = new ProgramEnrollment();
            enrollment.setStudent(student);
            enrollment.setProgram(program);
            enrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
            enrollment.setEnrollmentDate(LocalDateTime.now());
            entityManager.persist(enrollment);
            Term term = TermFixtures.newTerm();
            term.setYear(2026);
            term.setDescription("2026-CONC-" + suffix);
            term.setStatus(StatusType.ACTIVE);
            entityManager.persist(term);
            SubjectSection section = new SubjectSection();
            section.setName("Com " + suffix);
            section.setSubject(subject);
            section.setTerm(term);
            section.setStatus(StatusType.ACTIVE);
            entityManager.persist(section);
            SubjectSectionEnrollment approved = new SubjectSectionEnrollment();
            approved.setStudent(student);
            approved.setProgramEnrollment(enrollment);
            approved.setSubjectSection(section);
            approved.setStatus(EnrollmentStatus.APPROVED);
            approved.setFinalScore(Grade.of(BigDecimal.valueOf(8.0)));
            approved.setEnrolledAt(LocalDateTime.of(2026, 3, 1, 10, 0));
            approved.setAttemptNumber(1);
            entityManager.persist(approved);
            Person director = persistPerson("DIR" + suffix);
            if (withVerifiedRequest) {
                GraduationRequest request = new GraduationRequest();
                request.setProgramEnrollment(enrollment);
                request.setStatus(GraduationRequestStatus.ADMIN_VERIFIED);
                request.setRequestedAt(LocalDateTime.now());
                entityManager.persist(request);
            }
            entityManager.flush();
            return new Seed(enrollment.getId(), director.getId());
        });
    }

    private Callable<Object> actingAs(Long personId, Callable<Object> action) {
        return () -> {
            SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(personId.toString(), null));
            try {
                return action.call();
            } finally {
                SecurityContextHolder.clearContext();
            }
        };
    }

    private long countOf(String sql, Object... arguments) {
        return jdbc.queryForObject(sql, Long.class, arguments);
    }

    @Test
    void twoSimultaneousGraduationRequestsForTheSameEnrollmentLeaveASingleActiveRequest() throws Exception {
        Seed seed = seedEnrollmentWithCompletedPlan(false);

        List<ConcurrentRace.Outcome<Object>> outcomes = ConcurrentRace.run(List.of(
                actingAs(seed.directorPersonId(), () -> requestGraduation.request(seed.programEnrollmentId())),
                actingAs(seed.directorPersonId(), () -> requestGraduation.request(seed.programEnrollmentId()))));

        assertThat(outcomes).filteredOn(ConcurrentRace.Outcome::succeeded).hasSize(1);
        assertThat(countOf("select count(*) from graduation_request where program_enrollment_id = ? and status <> 'REJECTED'", seed.programEnrollmentId())).isEqualTo(1L);
        assertThat(countOf("select count(*) from graduation_request where program_enrollment_id = ?", seed.programEnrollmentId())).isEqualTo(1L);
    }

    @Test
    void twoSimultaneousApprovalsOfTheSameGraduationRequestEgressTheStudentOnlyOnce() throws Exception {
        Seed seed = seedEnrollmentWithCompletedPlan(true);
        Long requestId = jdbc.queryForObject("select id from graduation_request where program_enrollment_id = ?", Long.class, seed.programEnrollmentId());

        List<ConcurrentRace.Outcome<Object>> outcomes = ConcurrentRace.run(List.of(
                actingAs(seed.directorPersonId(), () -> approveGraduationRequest.approve(requestId)),
                actingAs(seed.directorPersonId(), () -> approveGraduationRequest.approve(requestId))));

        assertThat(outcomes).filteredOn(ConcurrentRace.Outcome::succeeded).hasSize(1);
        assertThat(jdbc.queryForObject("select status from graduation_request where id = ?", String.class, requestId)).isEqualTo("APPROVED");
        assertThat(jdbc.queryForObject("select status from program_enrollment where id = ?", String.class, seed.programEnrollmentId())).isEqualTo("COMPLETED");
        assertThat(countOf("select count(*) from graduation_request where program_enrollment_id = ? and status = 'APPROVED'", seed.programEnrollmentId())).isEqualTo(1L);
    }
}

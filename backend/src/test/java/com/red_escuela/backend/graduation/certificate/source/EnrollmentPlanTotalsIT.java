package com.red_escuela.backend.graduation.certificate.source;

import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanStatus;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.TestSubjectCodes;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.policy.GraduationProjection;
import com.red_escuela.backend.enrollment.policy.ProjectionStatus;
import com.red_escuela.backend.enrollment.service.GraduationProjectionReader;
import com.red_escuela.backend.graduation.certificate.engine.CertificateSnapshot;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.MutableClock;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class EnrollmentPlanTotalsIT extends AbstractIntegrationTest {

    private static final int V1_YEARS = 3;
    private static final int V1_HOURS = 1000;
    private static final int V2_YEARS = 5;
    private static final int V2_HOURS = 2000;
    private static final int REQUIRED_CREDITS = 12;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private GraduationProjectionReader projectionReader;

    @Autowired
    private ProgramGraduationSource programGraduationSource;

    private int sequence = 73000000;
    private Program program;
    private CurriculumPlan planV1;
    private CurriculumPlan planV2;

    @BeforeEach
    void createProgramWithTwoPlanVersions() {
        MutableClock.INSTANCE.setDate(LocalDate.of(2027, 3, 10));
        program = new Program();
        program.setName("Versioned program");
        program.setTotalYears(V2_YEARS);
        program.setTotalCreditsRequired(REQUIRED_CREDITS);
        program.setTotalHoursRequired(V2_HOURS);
        entityManager.persist(program);
        planV1 = persistPlan(1, CurriculumPlanStatus.EXPIRED, LocalDate.of(2020, 1, 1), V1_YEARS, V1_HOURS);
        planV2 = persistPlan(2, CurriculumPlanStatus.ACTIVE, LocalDate.of(2027, 3, 1), V2_YEARS, V2_HOURS);
        persistSubjectOf(planV1);
        persistSubjectOf(planV2);
        entityManager.flush();
    }

    @Test
    void projectionOfV1StudentUsesV1PlanDuration() {
        ProgramEnrollment enrollment = persistEnrollment(planV1, ProgramEnrollmentStatus.ENROLLED);

        GraduationProjection projection = projectionReader.readProjection(enrollment.getId());

        assertThat(projection.status()).isEqualTo(ProjectionStatus.PROJECTED);
        assertThat(projection.basis().creditsPerPeriod()).isEqualByComparingTo(new BigDecimal("2.00"));
    }

    @Test
    void projectionOfV2StudentUsesV2PlanDuration() {
        ProgramEnrollment enrollment = persistEnrollment(planV2, ProgramEnrollmentStatus.ENROLLED);

        GraduationProjection projection = projectionReader.readProjection(enrollment.getId());

        assertThat(projection.status()).isEqualTo(ProjectionStatus.PROJECTED);
        assertThat(projection.basis().creditsPerPeriod()).isEqualByComparingTo(new BigDecimal("1.20"));
    }

    @Test
    void certificateOfV1StudentUsesV1PlanHours() {
        ProgramEnrollment enrollment = persistEnrollment(planV1, ProgramEnrollmentStatus.COMPLETED);

        CertificateSnapshot snapshot = programGraduationSource.snapshotOf(enrollment.getId());

        assertThat(snapshot.hours()).isEqualTo(V1_HOURS);
    }

    @Test
    void certificateOfV2StudentUsesV2PlanHours() {
        ProgramEnrollment enrollment = persistEnrollment(planV2, ProgramEnrollmentStatus.COMPLETED);

        CertificateSnapshot snapshot = programGraduationSource.snapshotOf(enrollment.getId());

        assertThat(snapshot.hours()).isEqualTo(V2_HOURS);
    }

    private CurriculumPlan persistPlan(int version, CurriculumPlanStatus status, LocalDate validFrom, int years, int hours) {
        CurriculumPlan plan = CurriculumPlan.draftVersionOf(program, version, "Plan v" + version, validFrom,
                years, REQUIRED_CREDITS, hours);
        plan.setStatus(status);
        entityManager.persist(plan);
        return plan;
    }

    private void persistSubjectOf(CurriculumPlan plan) {
        Subject subject = new Subject();
        subject.setCode(TestSubjectCodes.next());
        subject.setName("Subject of plan v" + plan.getVersionNumber());
        entityManager.persist(subject);
        ProgramSubject programSubject = new ProgramSubject();
        programSubject.setProgram(program);
        programSubject.setPlan(plan);
        programSubject.setSubject(subject);
        programSubject.setCredits(REQUIRED_CREDITS);
        programSubject.setSortOrder(0);
        entityManager.persist(programSubject);
    }

    private ProgramEnrollment persistEnrollment(CurriculumPlan plan, ProgramEnrollmentStatus status) {
        Institution institution = new Institution();
        institution.setName("Plan totals institute");
        entityManager.persist(institution);
        Student student = new Student();
        student.setPerson(persistPerson());
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        ProgramEnrollment enrollment = new ProgramEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgram(program);
        enrollment.setPlan(plan);
        enrollment.setStatus(status);
        enrollment.setEnrollmentDate(LocalDateTime.of(2026, 3, 1, 9, 0));
        if (status == ProgramEnrollmentStatus.COMPLETED) {
            enrollment.setCompletionDate(LocalDateTime.of(2027, 3, 5, 9, 0));
        }
        entityManager.persist(enrollment);
        entityManager.flush();
        entityManager.clear();
        return enrollment;
    }

    private Person persistPerson() {
        String dni = String.valueOf(sequence++);
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Name" + dni);
        person.setLastname("Last" + dni);
        person.setDni(dni);
        person.setUsername(dni);
        person.setEmail(dni + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);
        return person;
    }
}

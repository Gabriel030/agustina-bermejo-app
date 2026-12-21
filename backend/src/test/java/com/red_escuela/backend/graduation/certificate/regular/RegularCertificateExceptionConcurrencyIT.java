package com.red_escuela.backend.graduation.certificate.regular;

import static com.red_escuela.backend.shared.domain.TestMoney.ars;
import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.support.BillingTestFixtures;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.ConcurrentRace.Outcome;
import com.red_escuela.backend.config.ConcurrentRace;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.graduation.certificate.regular.dto.CertificateExceptionResponse;
import com.red_escuela.backend.graduation.certificate.regular.dto.IssueRegularCertificateRequest;
import com.red_escuela.backend.graduation.certificate.regular.dto.RegularCertificateResponse;
import com.red_escuela.backend.graduation.certificate.regular.dto.RequestCertificateExceptionRequest;
import com.red_escuela.backend.graduation.certificate.regular.entity.OrganismKind;
import com.red_escuela.backend.graduation.certificate.regular.entity.RegularityKind;
import com.red_escuela.backend.graduation.certificate.regular.repository.RegularStudentCertificateRepository;
import com.red_escuela.backend.graduation.certificate.regular.usecase.ApproveCertificateExceptionUseCase;
import com.red_escuela.backend.graduation.certificate.regular.usecase.IssueRegularCertificateUseCase;
import com.red_escuela.backend.graduation.certificate.regular.usecase.RejectCertificateExceptionUseCase;
import com.red_escuela.backend.graduation.certificate.regular.usecase.RequestCertificateExceptionUseCase;
import com.red_escuela.backend.graduation.certificate.regular.usecase.WithdrawCertificateExceptionUseCase;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.MutableClock;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.UUID;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles("test")
class RegularCertificateExceptionConcurrencyIT extends AbstractIntegrationTest {

    private static final String REQUEST_REASON = "El alumno presentó un reclamo formal ante Defensa del Consumidor";
    private static final String APPROVAL_REASON = "Reclamo verificado con el expediente";
    private static final String REJECTION_REASON = "El reclamo no está respaldado";

    @Autowired
    private TransactionTemplate transactions;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private FeatureSnapshotHolder snapshotHolder;
    @Autowired
    private IssueRegularCertificateUseCase issueUseCase;
    @Autowired
    private RequestCertificateExceptionUseCase requestUseCase;
    @Autowired
    private ApproveCertificateExceptionUseCase approveUseCase;
    @Autowired
    private RejectCertificateExceptionUseCase rejectUseCase;
    @Autowired
    private WithdrawCertificateExceptionUseCase withdrawUseCase;

    private Long enrollmentId;
    private Long studentId;
    private Long staffId;
    private Long directorId;

    @BeforeEach
    void seedEnrolledStudentWithAttendanceAndDebt() {
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(2026, 11, 10, 10, 0));
        Long[] sectionEnrollmentId = new Long[1];
        transactions.executeWithoutResult(status -> {
            CycleTestFixtures fixtures = new CycleTestFixtures(entityManager);
            Institution institution = new Institution();
            institution.setName("Instituto de prueba");
            entityManager.persist(institution);
            Student student = new Student();
            student.setPerson(fixtures.person());
            student.setInstitution(institution);
            student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
            entityManager.persist(student);
            Program program = fixtures.program();
            ProgramEnrollment enrollment = new ProgramEnrollment();
            enrollment.setStudent(student);
            enrollment.setProgram(program);
            enrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
            enrollment.setEnrollmentDate(LocalDateTime.of(2026, 3, 1, 10, 0));
            entityManager.persist(enrollment);
            SubjectSection section = fixtures.section(fixtures.subject(), fixtures.term(2026), StatusType.ACTIVE, null);
            section.setMaxAbsenceRate(Percentage.ofPoints(new BigDecimal("25")));
            SubjectSectionEnrollment sectionEnrollment = new SubjectSectionEnrollment();
            sectionEnrollment.setStudent(student);
            sectionEnrollment.setProgramEnrollment(enrollment);
            sectionEnrollment.setSubjectSection(section);
            sectionEnrollment.setStatus(EnrollmentStatus.ENROLLED);
            sectionEnrollment.setEnrolledAt(LocalDateTime.of(2026, 3, 1, 10, 0));
            entityManager.persist(sectionEnrollment);
            entityManager.flush();
            enrollmentId = enrollment.getId();
            studentId = student.getId();
            sectionEnrollmentId[0] = sectionEnrollment.getId();
            staffId = persistPerson("ADMINISTRATIVO").getId();
            directorId = persistPerson("DIRECTOR").getId();
        });
        recordAttendance(sectionEnrollmentId[0], 9);
        setBillingMode("FULL");
        addOverdueInstallment();
    }

    @AfterEach
    void restoreBillingMode() {
        jdbc.update("update regular_certificate_settings set validity_days = 30, exception_validity_days = 7, evidence_required = false");
        setBillingMode("FULL");
    }

    @RepeatedTest(5)
    void twoIssuancesWithTheSameApprovedExceptionIssueOneCertificateAndConsumeItOnce() throws Exception {
        Long exceptionId = approvedExceptionId();
        Callable<RegularCertificateResponse> first = ConcurrentRace.asActor(staffId, () -> issueWith(exceptionId));
        Callable<RegularCertificateResponse> second = ConcurrentRace.asActor(staffId, () -> issueWith(exceptionId));

        List<Outcome<RegularCertificateResponse>> outcomes = ConcurrentRace.run(List.of(first, second));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        Long certificateId = outcomes.stream().filter(Outcome::succeeded).findFirst().orElseThrow().value().id();
        assertThat(exceptionStatus(exceptionId)).isEqualTo("CONSUMED");
        assertThat(jdbc.queryForObject("select consumed_certificate_id from certificate_exception_approval where id = ?", Long.class, exceptionId)).isEqualTo(certificateId);
        assertThat(jdbc.queryForObject("select count(*) from regular_student_certificate where exception_id = ?", Integer.class, exceptionId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from regular_student_certificate where student_id = ?", Integer.class, studentId)).isEqualTo(1);
        assertThat(statusChanges(exceptionId, "CONSUME")).isEqualTo(1);
        assertThat(statusChanges(exceptionId, "APPROVE")).isEqualTo(1);
    }

    @RepeatedTest(5)
    void approvingAndRejectingTheSameExceptionLeavesOneConsistentDecision() throws Exception {
        Long exceptionId = requestedExceptionId();
        Callable<Object> approval = ConcurrentRace.asActor(directorId, () -> approveUseCase.approve(exceptionId, APPROVAL_REASON));
        Callable<Object> rejection = ConcurrentRace.asActor(directorId, () -> rejectUseCase.reject(exceptionId, REJECTION_REASON));

        List<Outcome<Object>> outcomes = ConcurrentRace.run(List.of(approval, rejection));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        String decision = exceptionStatus(exceptionId);
        assertThat(decision).isIn("APPROVED", "REJECTED");
        assertThat(jdbc.queryForObject("select decision_reason from certificate_exception_approval where id = ?", String.class, exceptionId))
                .isEqualTo("APPROVED".equals(decision) ? APPROVAL_REASON : REJECTION_REASON);
        assertThat(statusChanges(exceptionId, "APPROVE") + statusChanges(exceptionId, "REJECT")).isEqualTo(1);
        assertThat(statusChanges(exceptionId, "APPROVED".equals(decision) ? "APPROVE" : "REJECT")).isEqualTo(1);
    }

    @RepeatedTest(5)
    void approvingWhileTheRequesterWithdrawsLeavesOneConsistentOutcome() throws Exception {
        Long exceptionId = requestedExceptionId();
        Callable<Object> approval = ConcurrentRace.asActor(directorId, () -> approveUseCase.approve(exceptionId, APPROVAL_REASON));
        Callable<Object> withdrawal = ConcurrentRace.asActor(staffId, () -> withdrawUseCase.withdraw(exceptionId));

        List<Outcome<Object>> outcomes = ConcurrentRace.run(List.of(approval, withdrawal));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        String outcome = exceptionStatus(exceptionId);
        assertThat(outcome).isIn("APPROVED", "WITHDRAWN");
        assertThat(statusChanges(exceptionId, "APPROVED".equals(outcome) ? "APPROVE" : "WITHDRAW")).isEqualTo(1);
        assertThat(statusChanges(exceptionId, "APPROVED".equals(outcome) ? "WITHDRAW" : "APPROVE")).isZero();
    }

    private int statusChanges(Long exceptionId, String event) {
        return jdbc.queryForObject("select count(*) from certificate_exception_status_change where approval_id = ? and event = ?", Integer.class, exceptionId, event);
    }

    private Long requestedExceptionId() {
        return actingAs(staffId, () -> requestUseCase.request(new RequestCertificateExceptionRequest(RegularityKind.PROGRAM, enrollmentId,
                OrganismKind.EDUCATION_MINISTRY, "EXP-77/2026", REQUEST_REASON)).id());
    }

    private <T> T actingAs(Long personId, java.util.function.Supplier<T> action) {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(personId.toString(), null));
        try {
            return action.get();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private Long approvedExceptionId() {
        Long id = requestedExceptionId();
        actingAs(directorId, () -> approveUseCase.approve(id, APPROVAL_REASON));
        return id;
    }

    private RegularCertificateResponse issueWith(Long exceptionId) {
        return issueUseCase.issue(new IssueRegularCertificateRequest(RegularityKind.PROGRAM, enrollmentId, false, null, exceptionId));
    }

    private String exceptionStatus(Long id) {
        return jdbc.queryForObject("select status from certificate_exception_approval where id = ?", String.class, id);
    }

    private void setBillingMode(String mode) {
        jdbc.update("update platform_feature set enabled = ?, mode = ? where code = 'BILLING'", !"OFF".equals(mode), mode);
        snapshotHolder.refresh();
    }

    private Person persistPerson(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setName("Persona");
        person.setLastname(suffix);
        person.setDni(suffix.substring(0, 12));
        person.setUsername("exception." + suffix);
        person.setEmail("exception." + suffix + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }

    private void recordAttendance(Long sectionEnrollmentId, int present) {
        transactions.executeWithoutResult(status -> {
            SubjectSectionEnrollment sectionEnrollment = entityManager.find(SubjectSectionEnrollment.class, sectionEnrollmentId);
            var instructor = new CycleTestFixtures(entityManager).instructor();
            for (int day = 0; day < present + 1; day++) {
                Attendance attendance = new Attendance();
                attendance.setProgramSubjectSectionEnrollment(sectionEnrollment);
                attendance.setClassDate(LocalDate.of(2026, 4, 1).plusDays(day));
                attendance.setStatus(day < present ? AttendanceStatus.PRESENT : AttendanceStatus.ABSENT);
                attendance.setRecordedBy(instructor);
                entityManager.persist(attendance);
            }
        });
    }

    private void addOverdueInstallment() {
        transactions.executeWithoutResult(status -> {
            ProgramEnrollment enrollment = entityManager.find(ProgramEnrollment.class, enrollmentId);
            BillingTestFixtures.invoice().forProgramEnrollment(enrollment).ofType(FeeType.MONTHLY_INSTALLMENT)
                    .forPeriod(YearMonth.of(2026, 3)).dueOn(LocalDate.of(2026, 3, 10)).withBaseAmount(ars(15000)).build();
        });
    }
}

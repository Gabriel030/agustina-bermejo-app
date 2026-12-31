package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.ConcurrentRace;
import com.red_escuela.backend.config.ConcurrentRace.Outcome;
import com.red_escuela.backend.enrollment.exception.InvalidProgramEnrollmentApplicationStateException;
import com.red_escuela.backend.enrollment.support.StudentDocumentFixtures;
import com.red_escuela.backend.enrollment.usecase.programenrollmentapplication.ApproveProgramEnrollmentApplicationCommand;
import com.red_escuela.backend.enrollment.usecase.programenrollmentapplication.ApproveProgramEnrollmentApplicationUseCase;
import com.red_escuela.backend.enrollment.usecase.programenrollmentapplication.RequestProgramEnrollmentApplicationCommand;
import com.red_escuela.backend.enrollment.usecase.programenrollmentapplication.RequestProgramEnrollmentApplicationUseCase;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.TermFixtures;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;

import static com.red_escuela.backend.shared.domain.TestMoney.ars;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ProgramEnrollmentApplicationApprovalConcurrencyIT extends AbstractIntegrationTest {

    @Autowired
    private ApproveProgramEnrollmentApplicationUseCase approveApplication;
    @Autowired
    private ProgramEnrollmentApplicationRejection applicationRejection;
    @Autowired
    private RequestProgramEnrollmentApplicationUseCase requestApplication;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long applicationId;
    private Person firstReviewer;
    private Person secondReviewer;

    @BeforeEach
    void persistPendingApplicationWithAdmissionFee() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            Institution institution = new Institution();
            institution.setName("Instituto " + System.nanoTime());
            entityManager.persist(institution);
            Student student = new Student();
            student.setPerson(persistPerson("9" + System.nanoTime()));
            student.setInstitution(institution);
            student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
            entityManager.persist(student);
            StudentDocumentFixtures.persistAllRequiredDocuments(entityManager, student);
            Program program = new Program();
            program.setVisibleInCatalog(true);
            program.setName("Carrera " + System.nanoTime());
            program.setTotalYears(3);
            program.setTotalCreditsRequired(0);
            entityManager.persist(program);
            com.red_escuela.backend.billing.support.PriceFixtures.persistProgramCatalogPrices(program.getId());
            Person director = persistPerson("DIR" + System.nanoTime());
            Term term = TermFixtures.newTerm();
            term.setYear(2026);
            term.setStatus(StatusType.ACTIVE);
            entityManager.persist(term);
            ProgramYearBillingTemplate template = new ProgramYearBillingTemplate();
            template.setProgram(program);
            template.setTerm(term);
            com.red_escuela.backend.billing.planning.TestTemplateTerms.setRecurringFeeInvoicesCount(template, 10);
            template.setCreatedByPersonId(director.getId());
            entityManager.persist(template);
            com.red_escuela.backend.billing.planning.TestTemplateTerms.publish(entityManager, template);
            ProgramCohort cohort = new ProgramCohort();
            cohort.markOpened(java.time.LocalDateTime.of(2000, 1, 1, 0, 0));
            cohort.setTemplateId(template.getId());
            cohort.setProgramId(template.programId());
            cohort.setTermId(template.termId());
            cohort.setIntake(CohortIntake.FIRST);
            cohort.setAdmissionStart(LocalDate.now().minusDays(30));
            cohort.setAdmissionEnd(LocalDate.now().plusDays(5));
            cohort.setCursadaStart(LocalDate.now());
            cohort.setCreatedBy(director);
            entityManager.persist(cohort);
            com.red_escuela.backend.billing.support.PriceFixtures.persistPriceVersion(program.getId(), null, FeeType.ENROLLMENT_FEE,
                    "Matricula de prueba", ars(BigDecimal.valueOf(50000)), LocalDate.now().minusDays(1), director.getId());
            entityManager.flush();
            applicationId = requestApplication.request(new RequestProgramEnrollmentApplicationCommand(student, program.getId(), cohort.getId())).getId();
            firstReviewer = persistReviewer("PREC1" + System.nanoTime());
            secondReviewer = persistReviewer("PREC2" + System.nanoTime());
        });
    }

    private Callable<Object> approval(Person reviewer, String key) {
        return () -> approveApplication.approve(new ApproveProgramEnrollmentApplicationCommand(applicationId, reviewer).withIdempotencyKey(key));
    }

    @RepeatedTest(3)
    void twoReviewersApprovingTheSameApplicationIssueASingleAdmissionInvoice() throws Exception {
        long invoicesBefore = count("invoice");

        List<Outcome<Object>> outcomes = ConcurrentRace.run(List.of(approval(firstReviewer, "key-first"), approval(secondReviewer, "key-second")));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        assertThat(outcomes).filteredOn(outcome -> !outcome.succeeded()).singleElement()
                .satisfies(outcome -> assertThat(outcome.failure()).isInstanceOf(InvalidProgramEnrollmentApplicationStateException.class));
        assertThat(statusOf()).isEqualTo("APPROVED");
        assertThat(count("invoice") - invoicesBefore).isEqualTo(1);
    }

    @RepeatedTest(3)
    void twoRetriesOfTheSameApprovalWithTheSameKeyBothSucceedAndIssueASingleAdmissionInvoice() throws Exception {
        long invoicesBefore = count("invoice");

        List<Outcome<Object>> outcomes = ConcurrentRace.run(List.of(approval(firstReviewer, "key-retry"), approval(firstReviewer, "key-retry")));

        assertThat(outcomes).allMatch(Outcome::succeeded);
        assertThat(statusOf()).isEqualTo("APPROVED");
        assertThat(count("invoice") - invoicesBefore).isEqualTo(1);
    }

    @RepeatedTest(3)
    void anApprovalRacingARejectionOfTheSameApplicationLeavesOneConsistentDecision() throws Exception {
        long invoicesBefore = count("invoice");
        Callable<Object> rejection = () -> applicationRejection.reject(applicationId, secondReviewer, "Documentación incompleta");

        List<Outcome<Object>> outcomes = ConcurrentRace.run(List.of(approval(firstReviewer, "key-race"), rejection));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        assertThat(outcomes).filteredOn(outcome -> !outcome.succeeded()).singleElement()
                .satisfies(outcome -> assertThat(outcome.failure()).isInstanceOf(InvalidProgramEnrollmentApplicationStateException.class));
        String decision = statusOf();
        assertThat(decision).isIn("APPROVED", "REJECTED");
        assertThat(count("invoice") - invoicesBefore).isEqualTo("APPROVED".equals(decision) ? 1 : 0);
        assertThat(jdbcTemplate.queryForObject("select rejection_reason from program_enrollment_application where id = ?", String.class, applicationId))
                .isEqualTo("APPROVED".equals(decision) ? null : "Documentación incompleta");
    }

    private long count(String table) {
        return jdbcTemplate.queryForObject("select count(*) from " + table, Long.class);
    }

    private String statusOf() {
        return jdbcTemplate.queryForObject("select status from program_enrollment_application where id = ?", String.class, applicationId);
    }

    private Person persistReviewer(String key) {
        Person reviewer = persistPerson(key);
        reviewer.getRoles().add(roleRepository.findByName("PRECEPTOR").orElseThrow());
        return reviewer;
    }

    private Person persistPerson(String key) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Persona");
        person.setLastname(key);
        person.setDni(key);
        person.setUsername(key);
        person.setEmail(key + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);
        return person;
    }
}

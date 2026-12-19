package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.ConcurrentRace;
import com.red_escuela.backend.config.ConcurrentRace.Outcome;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplication;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplicationStatus;
import com.red_escuela.backend.enrollment.exception.InvalidProgramEnrollmentApplicationStateException;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.domain.Address;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ProgramEnrollmentApplicationRejectionConcurrencyIT extends AbstractIntegrationTest {

    @Autowired
    private ProgramEnrollmentApplicationRejection applicationRejection;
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
    void persistPendingApplication() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            Institution institution = new Institution();
            institution.setName("Instituto de prueba");
            entityManager.persist(institution);
            Student student = new Student();
            student.setPerson(persistPerson("S" + System.nanoTime()));
            student.setInstitution(institution);
            student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
            entityManager.persist(student);
            Program program = new Program();
            program.setVisibleInCatalog(true);
            program.setName("Diseño Gráfico");
            program.setTotalYears(3);
            program.setTotalCreditsRequired(0);
            entityManager.persist(program);
            firstReviewer = persistPerson("R1" + System.nanoTime());
            secondReviewer = persistPerson("R2" + System.nanoTime());
            ProgramEnrollmentApplication application = new ProgramEnrollmentApplication();
            application.setStudent(student);
            application.setProgram(program);
            application.setStatus(ProgramEnrollmentApplicationStatus.PENDING);
            application.setRequestedAt(LocalDateTime.now());
            entityManager.persist(application);
            applicationId = application.getId();
        });
    }

    @RepeatedTest(3)
    void twoReviewersRejectingTheSamePendingApplicationLetOneWinAndTheOtherGetsTheStateError() throws Exception {
        Callable<Object> first = () -> applicationRejection.reject(applicationId, firstReviewer, "Motivo del primero");
        Callable<Object> second = () -> applicationRejection.reject(applicationId, secondReviewer, "Motivo del segundo");

        List<Outcome<Object>> outcomes = ConcurrentRace.run(List.of(first, second));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        assertThat(outcomes).filteredOn(outcome -> !outcome.succeeded()).singleElement()
                .satisfies(outcome -> assertThat(outcome.failure()).isInstanceOf(InvalidProgramEnrollmentApplicationStateException.class));
        assertThat(jdbcTemplate.queryForObject("select status from program_enrollment_application where id = ?", String.class, applicationId))
                .isEqualTo("REJECTED");
        assertThat(jdbcTemplate.queryForObject("select rejection_reason from program_enrollment_application where id = ?", String.class, applicationId))
                .isIn("Motivo del primero", "Motivo del segundo");
    }

    @RepeatedTest(3)
    void twoRetriesOfTheSameRejectionWithTheSameKeyBothReturnTheSingleDecision() throws Exception {
        Callable<Object> first = () -> applicationRejection.reject(applicationId, firstReviewer, "Documentación ilegible", "key-1");
        Callable<Object> second = () -> applicationRejection.reject(applicationId, firstReviewer, "Documentación ilegible", "key-1");

        List<Outcome<Object>> outcomes = ConcurrentRace.run(List.of(first, second));

        assertThat(outcomes).allMatch(Outcome::succeeded);
        assertThat(jdbcTemplate.queryForObject("select rejection_reason from program_enrollment_application where id = ?", String.class, applicationId))
                .isEqualTo("Documentación ilegible");
        assertThat(jdbcTemplate.queryForObject("select status from program_enrollment_application where id = ?", String.class, applicationId))
                .isEqualTo("REJECTED");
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
}

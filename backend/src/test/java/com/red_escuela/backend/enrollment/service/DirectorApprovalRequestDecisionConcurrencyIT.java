package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.ConcurrentRace;
import com.red_escuela.backend.config.ConcurrentRace.Outcome;
import com.red_escuela.backend.enrollment.entity.DirectorApprovalRequest;
import com.red_escuela.backend.enrollment.entity.ExceptionType;
import com.red_escuela.backend.enrollment.usecase.directorapproval.ApproveDirectorApprovalRequestUseCase;
import com.red_escuela.backend.enrollment.usecase.directorapproval.DecideDirectorApprovalRequestCommand;
import com.red_escuela.backend.enrollment.usecase.directorapproval.RejectDirectorApprovalRequestUseCase;
import com.red_escuela.backend.identity.entity.Person;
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
class DirectorApprovalRequestDecisionConcurrencyIT extends AbstractIntegrationTest {

    @Autowired
    private ApproveDirectorApprovalRequestUseCase approveRequest;
    @Autowired
    private RejectDirectorApprovalRequestUseCase rejectRequest;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long requestId;
    private Long firstDirectorId;
    private Long secondDirectorId;

    @BeforeEach
    void persistRequestedExceptionAndTwoDirectors() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            ProgramEnrollmentRaceFixtures fixtures = new ProgramEnrollmentRaceFixtures(entityManager);
            var program = fixtures.cycle().program();
            var programEnrollment = fixtures.programEnrollment(program);
            DirectorApprovalRequest request = DirectorApprovalRequest.open(ExceptionType.LATE_EXAM, programEnrollment, fixtures.cycle().subject(),
                    "Motivo", persistPerson("REQ" + System.nanoTime()), LocalDateTime.now());
            entityManager.persist(request);
            firstDirectorId = persistPerson("DIR1" + System.nanoTime()).getId();
            secondDirectorId = persistPerson("DIR2" + System.nanoTime()).getId();
            entityManager.flush();
            requestId = request.getId();
        });
    }

    @RepeatedTest(5)
    void twoDirectorsApprovingTheSameRequestLetOneWinAndRecordASingleDecision() throws Exception {
        Callable<Object> first = ConcurrentRace.asActor(firstDirectorId, () -> approveRequest.approve(new DecideDirectorApprovalRequestCommand(requestId, "primero")));
        Callable<Object> second = ConcurrentRace.asActor(secondDirectorId, () -> approveRequest.approve(new DecideDirectorApprovalRequestCommand(requestId, "segundo")));

        List<Outcome<Object>> outcomes = ConcurrentRace.run(List.of(first, second));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        assertThat(statusOf()).isEqualTo("APPROVED");
        assertThat(jdbcTemplate.queryForObject("select decided_by_id from director_approval_request where id = ?", Long.class, requestId))
                .isIn(firstDirectorId, secondDirectorId);
        assertThat(jdbcTemplate.queryForObject("select decision_notes from director_approval_request where id = ?", String.class, requestId))
                .isIn("primero", "segundo");
    }

    @RepeatedTest(5)
    void anApprovalRacingARejectionOfTheSameRequestLeavesOneConsistentDecision() throws Exception {
        Callable<Object> approval = ConcurrentRace.asActor(firstDirectorId, () -> approveRequest.approve(new DecideDirectorApprovalRequestCommand(requestId, "aprobada")));
        Callable<Object> rejection = ConcurrentRace.asActor(secondDirectorId, () -> rejectRequest.reject(new DecideDirectorApprovalRequestCommand(requestId, "rechazada")));

        List<Outcome<Object>> outcomes = ConcurrentRace.run(List.of(approval, rejection));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        String decision = statusOf();
        assertThat(decision).isIn("APPROVED", "REJECTED");
        assertThat(jdbcTemplate.queryForObject("select decision_notes from director_approval_request where id = ?", String.class, requestId))
                .isEqualTo("APPROVED".equals(decision) ? "aprobada" : "rechazada");
        assertThat(jdbcTemplate.queryForObject("select decided_by_id from director_approval_request where id = ?", Long.class, requestId))
                .isEqualTo("APPROVED".equals(decision) ? firstDirectorId : secondDirectorId);
    }

    private String statusOf() {
        return jdbcTemplate.queryForObject("select status from director_approval_request where id = ?", String.class, requestId);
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

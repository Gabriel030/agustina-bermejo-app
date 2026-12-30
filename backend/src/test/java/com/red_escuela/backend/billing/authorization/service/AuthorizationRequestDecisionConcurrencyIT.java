package com.red_escuela.backend.billing.authorization.service;

import com.red_escuela.backend.billing.authorization.domain.AuthorizationRequest;
import com.red_escuela.backend.billing.authorization.usecase.RejectAuthorizationRequestUseCase;
import com.red_escuela.backend.billing.authorization.usecase.WithdrawAuthorizationRequestUseCase;
import com.red_escuela.backend.billing.operation.AuthorizationPermission;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.ConcurrentRace;
import com.red_escuela.backend.config.ConcurrentRace.Outcome;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.RoleRepository;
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

import java.time.Instant;
import java.util.List;
import java.util.concurrent.Callable;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class AuthorizationRequestDecisionConcurrencyIT extends AbstractIntegrationTest {

    private static final String[] DIRECTOR_AUTHORITIES = {"ROLE_DIRECTOR"};

    @Autowired
    private RejectAuthorizationRequestUseCase rejectRequest;
    @Autowired
    private WithdrawAuthorizationRequestUseCase withdrawRequest;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long requestId;
    private Long requesterId;
    private Long firstDirectorId;
    private Long secondDirectorId;

    @BeforeEach
    void persistPendingRequestAndTwoDirectors() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            requesterId = persistPerson("REQ" + System.nanoTime(), "ADMINISTRATIVO").getId();
            firstDirectorId = persistPerson("DIR1" + System.nanoTime(), "DIRECTOR").getId();
            secondDirectorId = persistPerson("DIR2" + System.nanoTime(), "DIRECTOR").getId();
            AuthorizationRequest request = AuthorizationRequest.open(BillingOperationType.CREATE_LATE_PAYMENT_SETTINGS, "{}",
                    AuthorizationPermission.DECIDE_AUTHORIZATION_REQUEST, "Requires the director", requesterId, null, Instant.now());
            entityManager.persist(request);
            entityManager.flush();
            requestId = request.getId();
        });
    }

    @RepeatedTest(5)
    void twoDirectorsRejectingTheSameRequestLetOneWinAndRecordASingleDecision() throws Exception {
        Callable<Object> first = ConcurrentRace.asActor(firstDirectorId, DIRECTOR_AUTHORITIES, () -> rejectRequest.reject(requestId, "no corresponde"));
        Callable<Object> second = ConcurrentRace.asActor(secondDirectorId, DIRECTOR_AUTHORITIES, () -> rejectRequest.reject(requestId, "tampoco"));

        List<Outcome<Object>> outcomes = ConcurrentRace.run(List.of(first, second));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        assertThat(statusOf()).isEqualTo("REJECTED");
        assertThat(jdbcTemplate.queryForObject("select decided_by_id from authorization_request where id = ?", Long.class, requestId))
                .isIn(firstDirectorId, secondDirectorId);
        assertThat(statusChangesTo("REJECTED")).isEqualTo(1);
    }

    @RepeatedTest(5)
    void aRejectionRacingTheRequesterWithdrawingLeavesASingleTerminalState() throws Exception {
        Callable<Object> rejection = ConcurrentRace.asActor(firstDirectorId, DIRECTOR_AUTHORITIES, () -> rejectRequest.reject(requestId, "no corresponde"));
        Callable<Object> withdrawal = ConcurrentRace.asActor(requesterId, () -> withdrawRequest.withdraw(requestId));

        List<Outcome<Object>> outcomes = ConcurrentRace.run(List.of(rejection, withdrawal));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        String terminal = statusOf();
        assertThat(terminal).isIn("REJECTED", "WITHDRAWN");
        assertThat(statusChangesTo(terminal)).isEqualTo(1);
        assertThat(statusChangesTo("REJECTED") + statusChangesTo("WITHDRAWN")).isEqualTo(1);
    }

    private String statusOf() {
        return jdbcTemplate.queryForObject("select status from authorization_request where id = ?", String.class, requestId);
    }

    private Integer statusChangesTo(String status) {
        return jdbcTemplate.queryForObject("select count(*) from authorization_request_status_change where authorization_request_id = ? and to_status = ?",
                Integer.class, requestId, status);
    }

    private Person persistPerson(String key, String roleName) {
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
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        return person;
    }
}

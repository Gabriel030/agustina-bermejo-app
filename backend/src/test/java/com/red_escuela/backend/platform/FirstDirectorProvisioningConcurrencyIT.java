package com.red_escuela.backend.platform;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.ConcurrentRace;
import com.red_escuela.backend.config.ConcurrentRace.Outcome;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.platform.domain.FirstDirectorProvisioning;
import com.red_escuela.backend.platform.domain.FirstDirectorProvisioningCommand;
import com.red_escuela.backend.platform.usecase.ProvisionFirstDirectorUseCase;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.DocumentType;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import java.util.List;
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
class FirstDirectorProvisioningConcurrencyIT extends AbstractIntegrationTest {

    private static final String REASON = "Alta del primer instituto";

    @Autowired
    private ProvisionFirstDirectorUseCase provisionFirstDirector;
    @Autowired
    private TransactionTemplate transactions;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JdbcTemplate jdbc;

    private Long platformAdminId;

    @BeforeEach
    void cleanStateAndPersistPlatformAdmin() {
        cleanProvisioningState();
        platformAdminId = transactions.execute(status -> persistPlatformAdmin().getId());
    }

    @AfterEach
    void cleanUp() {
        cleanProvisioningState();
    }

    @RepeatedTest(5)
    void twoProvisioningsWithDifferentKeysAndDirectorsCreateOneInstitutionOneDirectorAndOneLogEntry() throws Exception {
        Callable<FirstDirectorProvisioning> first = ConcurrentRace.asActor(platformAdminId,
                () -> provisionFirstDirector.provision(command("key-a", "dir.a@example.com", "30111222")));
        Callable<FirstDirectorProvisioning> second = ConcurrentRace.asActor(platformAdminId,
                () -> provisionFirstDirector.provision(command("key-b", "dir.b@example.com", "30111333")));

        List<Outcome<FirstDirectorProvisioning>> outcomes = ConcurrentRace.run(List.of(first, second));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        assertThat(outcomes).filteredOn(outcome -> !outcome.succeeded())
                .extracting(outcome -> outcome.failure().getClass().getSimpleName()).containsExactly("DirectorAlreadyExistsException");
        FirstDirectorProvisioning winner = outcomes.stream().filter(Outcome::succeeded).findFirst().orElseThrow().value();
        assertThat(count("person_role pr join role r on r.id = pr.role_id where r.name = 'DIRECTOR'")).isEqualTo(1);
        assertThat(count("institution")).isEqualTo(1);
        assertThat(count("platform_provisioning_log")).isEqualTo(1);
        assertThat(jdbc.queryForObject("select director_person_id from platform_provisioning_log", Long.class)).isEqualTo(winner.directorPersonId());
        assertThat(jdbc.queryForObject("select actor_person_id from platform_provisioning_log", Long.class)).isEqualTo(platformAdminId);
        assertThat(jdbc.queryForObject("select reason from platform_provisioning_log", String.class)).isEqualTo(REASON);
    }

    @RepeatedTest(5)
    void theSameKeyWithDifferentPayloadsLetsOneWinAndRejectsTheOtherAsKeyReuse() throws Exception {
        Callable<FirstDirectorProvisioning> first = ConcurrentRace.asActor(platformAdminId,
                () -> provisionFirstDirector.provision(command("key-shared", "dir.a@example.com", "30111222")));
        Callable<FirstDirectorProvisioning> second = ConcurrentRace.asActor(platformAdminId,
                () -> provisionFirstDirector.provision(command("key-shared", "dir.b@example.com", "30111333")));

        List<Outcome<FirstDirectorProvisioning>> outcomes = ConcurrentRace.run(List.of(first, second));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        assertThat(outcomes).filteredOn(outcome -> !outcome.succeeded())
                .extracting(outcome -> outcome.failure().getClass().getSimpleName()).containsExactly("IdempotencyKeyReusedException");
        assertThat(count("person_role pr join role r on r.id = pr.role_id where r.name = 'DIRECTOR'")).isEqualTo(1);
        assertThat(count("institution")).isEqualTo(1);
        assertThat(count("platform_provisioning_log where idempotency_key = 'key-shared'")).isEqualTo(1);
    }

    private FirstDirectorProvisioningCommand command(String key, String email, String documentNumber) {
        return new FirstDirectorProvisioningCommand("Instituto Demo", "Dora", "Directora", email, DocumentType.DNI, documentNumber, REASON, key);
    }

    private long count(String fromAndWhere) {
        return jdbc.queryForObject("select count(*) from " + fromAndWhere, Long.class);
    }

    private void cleanProvisioningState() {
        jdbc.update("delete from platform_provisioning_log");
        jdbc.update("delete from person where username in ('30111222', '30111333') or email in ('dir.a@example.com', 'dir.b@example.com') or username ~ '^platform_admin[.][0-9a-f-]{36}$'");
        jdbc.update("delete from institution");
    }

    private Person persistPlatformAdmin() {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername("platform_admin." + suffix);
        person.setEmail("platform_admin." + suffix + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName("PLATFORM_ADMIN").orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}

package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.platform.model.FeatureCode;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.platform.panel.enabled=true",
        "app.platform.panel-client.enabled=true",
        "app.platform.panel-client.credential=ic_end-to-end-credential"})
class PanelSynchronizerEndToEndIT extends AbstractIntegrationTest {

    private static final int PORT = freePort();

    @DynamicPropertySource
    static void panelOverItself(DynamicPropertyRegistry registry) {
        registry.add("server.port", () -> PORT);
        registry.add("app.platform.panel-client.url", () -> "http://127.0.0.1:" + PORT);
    }

    @Autowired
    private PanelSynchronizer synchronizer;

    @Autowired
    private InstituteCredentialHasher credentialHasher;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private EntityManager entityManager;

    private Long instituteId;

    @BeforeEach
    void registerTheInstituteInThePanel() {
        Long personId = transactions.execute(status -> persistPerson().getId());
        instituteId = jdbc.queryForObject(
                "insert into platform_institute (name, web_address, created_at, created_by_id) values (?, ?, ?, ?) returning id",
                Long.class, "Instituto de prueba", "https://prueba.example.org", LocalDateTime.now(), personId);
        jdbc.update("insert into platform_institute_credential (institute_id, token_hash, created_at, created_by_id) values (?, ?, ?, ?)",
                instituteId, credentialHasher.hash("ic_end-to-end-credential"), LocalDateTime.now(), personId);
    }

    @AfterEach
    void clearRegistry() {
        jdbc.update("delete from platform_institute_module");
        jdbc.update("delete from platform_institute_credential");
        jdbc.update("delete from platform_institute");
    }

    @Test
    void theInstallationReportsItsModulesToThePanelWithItsOwnCredentialAndThenWaitsForTheInterval() {
        synchronizer.synchronizeIfDue();

        LocalDateTime firstContact = jdbc.queryForObject("select last_seen_at from platform_institute where id = ?", LocalDateTime.class, instituteId);
        assertThat(firstContact).isNotNull();
        assertThat(jdbc.queryForObject("select count(*) from platform_institute_module where institute_id = ?", Long.class, instituteId))
                .isEqualTo(FeatureCode.values().length);
        assertThat(jdbc.queryForObject("select enabled from platform_institute_module where institute_id = ? and code = 'ANALYTICS'", Boolean.class, instituteId))
                .isEqualTo(jdbc.queryForObject("select enabled from platform_feature where code = 'ANALYTICS'", Boolean.class));
        assertThat(jdbc.queryForObject("select mode from platform_institute_module where institute_id = ? and code = 'BILLING'", String.class, instituteId))
                .isEqualTo(jdbc.queryForObject("select mode from platform_feature where code = 'BILLING'", String.class));

        synchronizer.synchronizeIfDue();

        assertThat(jdbc.queryForObject("select last_seen_at from platform_institute where id = ?", LocalDateTime.class, instituteId)).isEqualTo(firstContact);
    }

    private Person persistPerson() {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername("e2e." + suffix);
        person.setEmail("e2e." + suffix + "@example.com");
        person.setName("Paula");
        person.setLastname("Plataforma");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }

    private static int freePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

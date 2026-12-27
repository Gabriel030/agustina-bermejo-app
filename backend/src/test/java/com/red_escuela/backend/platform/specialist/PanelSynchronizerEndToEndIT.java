package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import com.red_escuela.backend.platform.model.FeatureCode;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.MutableClock;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.platform.panel.enabled=true",
        "app.platform.panel-client.enabled=true",
        "app.platform.panel-client.credential=ic_end-to-end-credential",
        "app.platform.panel-client.tick=PT1H",
        "app.platform.panel-client.initial-delay=PT1H"})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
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
    private FeatureSnapshotHolder snapshotHolder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private EntityManager entityManager;

    private Long instituteId;
    private Long personId;
    private String adminToken;

    @BeforeEach
    void registerTheInstituteInThePanel() {
        personId = transactions.execute(status -> persistPerson("e2e", null).getId());
        adminToken = transactions.execute(status -> jwtService.generateAccessToken(persistPerson("admin", "PLATFORM_ADMIN")));
        instituteId = jdbc.queryForObject(
                "insert into platform_institute (name, web_address, created_at, created_by_id) values (?, ?, ?, ?) returning id",
                Long.class, "Instituto de prueba", "https://prueba.example.org", LocalDateTime.now(), personId);
        jdbc.update("insert into platform_institute_credential (institute_id, token_hash, created_at, created_by_id) values (?, ?, ?, ?)",
                instituteId, credentialHasher.hash("ic_end-to-end-credential"), LocalDateTime.now(), personId);
    }

    @AfterEach
    void restoreState() {
        jdbc.update("delete from platform_institute_branding_command");
        jdbc.update("delete from institution_branding");
        jdbc.update("delete from platform_instance_sample");
        jdbc.update("delete from platform_institute_feature_change");
        jdbc.update("delete from platform_institute_module");
        jdbc.update("delete from platform_institute_credential");
        jdbc.update("delete from platform_institute");
        jdbc.update("update platform_feature set enabled = true, version = 0, updated_by_id = null where code = 'ANALYTICS'");
        jdbc.update("delete from feature_change_log");
        snapshotHolder.refresh();
    }

    @Test
    @Order(1)
    void theInstallationReportsItsModulesAppliesTheChangesRequestedByThePanelAndReportsTheOutcome() throws Exception {
        synchronizer.synchronizeIfDue();

        LocalDateTime firstContact = jdbc.queryForObject("select last_seen_at from platform_institute where id = ?", LocalDateTime.class, instituteId);
        assertThat(firstContact).isNotNull();
        assertThat(jdbc.queryForObject("select count(*) from platform_institute_module where institute_id = ?", Long.class, instituteId))
                .isEqualTo(FeatureCode.values().length);
        assertThat(reportedAnalytics()).isTrue();
        assertThat(jdbc.queryForObject("select count(*) from platform_instance_sample where institute_id = ?", Long.class, instituteId)).isEqualTo(1L);
        assertThat(jdbc.queryForObject("select partial from platform_instance_sample where institute_id = ?", Boolean.class, instituteId)).isTrue();
        assertThat(jdbc.queryForObject("select db_size_bytes from platform_instance_sample where institute_id = ?", Long.class, instituteId)).isPositive();
        assertThat(jdbc.queryForObject("select mode from platform_institute_module where institute_id = ? and code = 'BILLING'", String.class, instituteId))
                .isEqualTo(jdbc.queryForObject("select mode from platform_feature where code = 'BILLING'", String.class));
        synchronizer.synchronizeIfDue();
        assertThat(jdbc.queryForObject("select last_seen_at from platform_institute where id = ?", LocalDateTime.class, instituteId)).isEqualTo(firstContact);

        mockMvc.perform(put("/platform/institutes/" + instituteId + "/features/ANALYTICS").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false,\"reason\":\"Apagamos analítica por mantenimiento\"}"))
                .andExpect(status().isAccepted());
        assertThat(changeStatus("ANALYTICS")).isEqualTo("PENDING");
        assertThat(analyticsEnabledLocally()).isTrue();

        MutableClock.INSTANCE.advance(Duration.ofMinutes(10));
        synchronizer.synchronizeIfDue();

        assertThat(analyticsEnabledLocally()).isFalse();
        assertThat(snapshotHolder.current().isEnabled(FeatureCode.ANALYTICS)).isFalse();
        assertThat(jdbc.queryForObject("select actor_kind from feature_change_log where code = 'ANALYTICS'", String.class)).isEqualTo("SERVICE");
        assertThat(jdbc.queryForObject("select actor_person_id from feature_change_log where code = 'ANALYTICS'", Long.class)).isNull();
        assertThat(jdbc.queryForObject("select reason from feature_change_log where code = 'ANALYTICS'", String.class))
                .isEqualTo("Pedido del panel central: Apagamos analítica por mantenimiento");
        assertThat(changeStatus("ANALYTICS")).isEqualTo("PENDING");

        synchronizer.synchronizeIfDue();

        assertThat(changeStatus("ANALYTICS")).isEqualTo("APPLIED");
        assertThat(reportedAnalytics()).isFalse();

        jdbc.update("insert into platform_institute_feature_change (institute_id, code, enabled, reason, requested_by_id, requested_at, status) values (?, 'NOT_A_MODULE', true, 'Módulo de una versión futura', ?, ?, 'PENDING')",
                instituteId, personId, LocalDateTime.now());
        MutableClock.INSTANCE.advance(Duration.ofMinutes(10));
        synchronizer.synchronizeIfDue();
        synchronizer.synchronizeIfDue();

        assertThat(changeStatus("NOT_A_MODULE")).isEqualTo("REJECTED");
        assertThat(jdbc.queryForObject("select rejection_code from platform_institute_feature_change where code = 'NOT_A_MODULE'", String.class))
                .isEqualTo("UNKNOWN_FEATURE");
    }

    @Test
    @Order(2)
    void theInstallationAppliesTheLogoRequestedByThePanelWithoutAuthorAndReportsTheOutcome() throws Exception {
        byte[] svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"10\" height=\"10\"></svg>".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        mockMvc.perform(multipart("/platform/institutes/" + instituteId + "/branding/LIGHT").file(new MockMultipartFile("file", "logo.svg", "image/svg+xml", svg))
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        }).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isAccepted());
        MutableClock.INSTANCE.advance(Duration.ofHours(3));

        synchronizer.synchronizeIfDue();

        assertThat(jdbc.queryForObject("select content_type from institution_branding where kind = 'LIGHT'", String.class)).isEqualTo("image/svg+xml");
        assertThat(jdbc.queryForObject("select updated_by_id from institution_branding where kind = 'LIGHT'", Long.class)).isNull();
        assertThat(brandingStatus("LIGHT")).isEqualTo("PENDING");

        synchronizer.synchronizeIfDue();

        assertThat(brandingStatus("LIGHT")).isEqualTo("APPLIED");
        assertThat(jdbc.queryForObject("select count(*) from platform_institute_branding_command where content is not null", Long.class)).isZero();

        mockMvc.perform(delete("/platform/institutes/" + instituteId + "/branding/LIGHT").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isAccepted());
        MutableClock.INSTANCE.advance(Duration.ofMinutes(10));
        synchronizer.synchronizeIfDue();
        synchronizer.synchronizeIfDue();

        assertThat(jdbc.queryForObject("select count(*) from institution_branding", Long.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from platform_institute_branding_command where status = 'APPLIED'", Long.class)).isEqualTo(2L);
    }

    private String brandingStatus(String kind) {
        return jdbc.queryForObject(
                "select status from platform_institute_branding_command where institute_id = ? and kind = ? order by id desc limit 1", String.class, instituteId, kind);
    }

    private boolean reportedAnalytics() {
        return jdbc.queryForObject("select enabled from platform_institute_module where institute_id = ? and code = 'ANALYTICS'", Boolean.class, instituteId);
    }

    private boolean analyticsEnabledLocally() {
        return jdbc.queryForObject("select enabled from platform_feature where code = 'ANALYTICS'", Boolean.class);
    }

    private String changeStatus(String code) {
        return jdbc.queryForObject("select status from platform_institute_feature_change where institute_id = ? and code = ?", String.class, instituteId, code);
    }

    private Person persistPerson(String prefix, String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername(prefix + "." + suffix);
        person.setEmail(prefix + "." + suffix + "@example.com");
        person.setName("Paula");
        person.setLastname("Plataforma");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        if (roleName != null) {
            Role role = roleRepository.findByName(roleName).orElseThrow();
            person.getRoles().add(role);
        }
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

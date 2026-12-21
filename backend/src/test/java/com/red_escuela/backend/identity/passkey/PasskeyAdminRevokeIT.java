package com.red_escuela.backend.identity.passkey;

import com.jayway.jsonpath.JsonPath;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.security.SecureRandom;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.passkey.enabled=true",
        "app.passkey.rp-id=plataforma.example.edu.ar",
        "app.passkey.allowed-origins=https://plataforma.example.edu.ar",
        "auth.rate-limit.passkey.capacity=1000"
})
class PasskeyAdminRevokeIT extends AbstractIntegrationTest {

    private static final String RP_ID = "plataforma.example.edu.ar";
    private static final String ORIGIN = "https://" + RP_ID;
    private static final String PREFIX = "passkey.admin.";
    private static final String PASSWORD = "Correcta123";
    private static final String REASON_BODY = "{\"reason\":\"Celular perdido\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    private Person administrative;
    private Person teacher;
    private Person preceptor;
    private Person deputyDirector;
    private Person student;
    private Long studentId;
    private SoftwareAuthenticator teacherDevice;

    @BeforeEach
    void createPeople() {
        cleanUp();
        administrative = createPerson("administrative", "79990301", "ADMINISTRATIVO");
        teacher = createPerson("teacher", "79990302", "DOCENTE");
        preceptor = createPerson("preceptor", "79990303", "PRECEPTOR");
        deputyDirector = createPerson("deputy", "79990304", "SUBDIRECTOR");
        student = createPerson("student", "79990305", "ALUMNO");
        studentId = createStudentRecord(student);
        teacherDevice = SoftwareAuthenticator.withRandomCredentialId();
    }

    @AfterEach
    void cleanUp() {
        String persons = "select id from person where username like '" + PREFIX + "%'";
        jdbcTemplate.update("delete from audit_log where entity_id in (" + persons + ") and entity_type = 'PERSON' and action like 'PASSKEY%'");
        jdbcTemplate.update("delete from passkey_challenge where person_id in (" + persons + ")");
        jdbcTemplate.update("delete from person_passkey where person_id in (" + persons + ")");
        jdbcTemplate.update("delete from person_passkey_handle where person_id in (" + persons + ")");
        jdbcTemplate.update("delete from refresh_token where person_id in (" + persons + ")");
        jdbcTemplate.update("delete from login_attempt where person_id in (" + persons + ")");
        jdbcTemplate.update("delete from student where person_id in (" + persons + ")");
        jdbcTemplate.update("delete from person_role where person_id in (" + persons + ")");
        jdbcTemplate.update("delete from person where username like '" + PREFIX + "%'");
        jdbcTemplate.update("delete from institution where name = 'Instituto passkey admin'");
    }

    @Test
    void adminRevokeRequiresPermission() throws Exception {
        seedPasskey(teacher.getId(), teacherDevice, RP_ID, "Celular");

        for (Person actor : List.of(teacher, preceptor)) {
            mockMvc.perform(delete("/staff/{id}/passkeys", teacher.getId()).header("Authorization", bearer(actor))
                            .contentType(MediaType.APPLICATION_JSON).content(REASON_BODY))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/staff/{id}/passkeys", teacher.getId()).header("Authorization", bearer(actor)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete("/students/{id}/passkeys", studentId).header("Authorization", bearer(actor))
                            .contentType(MediaType.APPLICATION_JSON).content(REASON_BODY))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/students/{id}/passkeys", studentId).header("Authorization", bearer(actor)))
                    .andExpect(status().isForbidden());
        }
        assertThat(activePasskeysOf(teacher.getId())).isEqualTo(1);
    }

    @Test
    void adminRevokeRequiresReason() throws Exception {
        seedPasskey(teacher.getId(), teacherDevice, RP_ID, "Celular");

        for (String body : List.of("{}", "{\"reason\":\"\"}", "{\"reason\":\"     \"}", "{\"reason\":\"cort\"}",
                "{\"reason\":\"" + "x".repeat(201) + "\"}")) {
            revokeStaff(teacher.getId(), body).andExpect(status().isBadRequest());
        }
        assertThat(activePasskeysOf(teacher.getId())).isEqualTo(1);
    }

    @Test
    void adminRevokeEndsSessionsAndAudits() throws Exception {
        seedPasskey(teacher.getId(), teacherDevice, RP_ID, "Celular");
        seedPasskey(teacher.getId(), SoftwareAuthenticator.withRandomCredentialId(), "otro.example.edu.ar", "Notebook");
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + teacher.getUsername() + "\",\"password\":\"" + PASSWORD + "\"}")).andExpect(status().isOk());
        int tokenVersionBefore = tokenVersionOf(teacher.getId());

        revokeStaff(teacher.getId(), REASON_BODY).andExpect(status().isNoContent());

        List<Map<String, Object>> revoked = jdbcTemplate.queryForList(
                "select revoked_at, revoked_by_person_id, revoke_reason from person_passkey where person_id = ?", teacher.getId());
        assertThat(revoked).hasSize(2).allSatisfy(row -> {
            assertThat(row.get("revoked_at")).isNotNull();
            assertThat(row.get("revoked_by_person_id")).isEqualTo(administrative.getId());
            assertThat(row.get("revoke_reason")).isEqualTo("Celular perdido");
        });
        assertThat(jdbcTemplate.queryForObject("select count(*) from refresh_token where person_id = ? and not revoked",
                Integer.class, teacher.getId())).isZero();
        assertThat(tokenVersionOf(teacher.getId())).isGreaterThan(tokenVersionBefore);
        List<Map<String, Object>> audits = jdbcTemplate.queryForList(
                "select entity_type, after_value, reason from audit_log where action = 'PASSKEYS_REVOKED' and entity_id = ?", teacher.getId());
        assertThat(audits).hasSize(1);
        assertThat(audits.get(0).get("entity_type")).isEqualTo("PERSON");
        assertThat(audits.get(0).get("reason")).isEqualTo("Celular perdido");
        assertThat((String) audits.get(0).get("after_value")).startsWith("count=2;ids=");
    }

    @Test
    void revokedPasskeyCannotLogIn() throws Exception {
        seedPasskey(teacher.getId(), teacherDevice, RP_ID, "Celular");
        signInWithPasskey(teacherDevice, teacher.getId(), 6).andExpect(status().isOk());

        revokeStaff(teacher.getId(), REASON_BODY).andExpect(status().isNoContent());

        signInWithPasskey(teacherDevice, teacher.getId(), 7)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY"));
    }

    @Test
    void listShowsOnlyActivePasskeysOfThatPerson() throws Exception {
        seedPasskey(teacher.getId(), teacherDevice, RP_ID, "Celular");
        seedPasskey(teacher.getId(), SoftwareAuthenticator.withRandomCredentialId(), "otro.example.edu.ar", "Notebook");
        seedPasskey(teacher.getId(), SoftwareAuthenticator.withRandomCredentialId(), RP_ID, "Vieja");
        jdbcTemplate.update("update person_passkey set revoked_at = now() where person_id = ? and device_name = 'Vieja'", teacher.getId());
        seedPasskey(preceptor.getId(), SoftwareAuthenticator.withRandomCredentialId(), RP_ID, "Ajena");

        mockMvc.perform(get("/staff/{id}/passkeys", teacher.getId()).header("Authorization", bearer(administrative)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].deviceName").value("Celular"))
                .andExpect(jsonPath("$.items[1].deviceName").value("Notebook"));
    }

    @Test
    void revokeStaffOfHigherRoleIsForbidden() throws Exception {
        seedPasskey(deputyDirector.getId(), SoftwareAuthenticator.withRandomCredentialId(), RP_ID, "Celular");

        revokeStaff(deputyDirector.getId(), REASON_BODY).andExpect(status().isForbidden());
        mockMvc.perform(get("/staff/{id}/passkeys", deputyDirector.getId()).header("Authorization", bearer(administrative)))
                .andExpect(status().isForbidden());

        assertThat(activePasskeysOf(deputyDirector.getId())).isEqualTo(1);
    }

    @Test
    void revokeWithoutPasskeysIsNoOp() throws Exception {
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + teacher.getUsername() + "\",\"password\":\"" + PASSWORD + "\"}")).andExpect(status().isOk());
        int tokenVersionBefore = tokenVersionOf(teacher.getId());

        revokeStaff(teacher.getId(), REASON_BODY).andExpect(status().isNoContent());

        assertThat(tokenVersionOf(teacher.getId())).isEqualTo(tokenVersionBefore);
        assertThat(jdbcTemplate.queryForObject("select count(*) from refresh_token where person_id = ? and not revoked",
                Integer.class, teacher.getId())).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("select count(*) from audit_log where action = 'PASSKEYS_REVOKED' and entity_id = ?",
                Integer.class, teacher.getId())).isZero();
    }

    @Test
    void studentPasskeysCanBeListedAndRevoked() throws Exception {
        seedPasskey(student.getId(), SoftwareAuthenticator.withRandomCredentialId(), RP_ID, "Celular");

        mockMvc.perform(get("/students/{id}/passkeys", studentId).header("Authorization", bearer(administrative)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1));
        mockMvc.perform(delete("/students/{id}/passkeys", studentId).header("Authorization", bearer(administrative))
                        .contentType(MediaType.APPLICATION_JSON).content(REASON_BODY))
                .andExpect(status().isNoContent());

        assertThat(activePasskeysOf(student.getId())).isZero();
        assertThat(jdbcTemplate.queryForObject("select count(*) from audit_log where action = 'PASSKEYS_REVOKED' and entity_id = ?",
                Integer.class, student.getId())).isEqualTo(1);
    }

    @Test
    void unknownOrWrongKindOfPersonReturns404() throws Exception {
        revokeStaff(student.getId(), REASON_BODY).andExpect(status().isNotFound());
        revokeStaff(999_999_999L, REASON_BODY).andExpect(status().isNotFound());
        mockMvc.perform(delete("/students/{id}/passkeys", 999_999_999L).header("Authorization", bearer(administrative))
                        .contentType(MediaType.APPLICATION_JSON).content(REASON_BODY))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/staff/{id}/passkeys", student.getId()).header("Authorization", bearer(administrative)))
                .andExpect(status().isNotFound());
    }

    private ResultActions revokeStaff(Long personId, String body) throws Exception {
        return mockMvc.perform(delete("/staff/{id}/passkeys", personId).header("Authorization", bearer(administrative))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String bearer(Person actor) {
        return "Bearer " + jwtService.generateAccessToken(actor);
    }

    private int activePasskeysOf(Long personId) {
        return jdbcTemplate.queryForObject("select count(*) from person_passkey where person_id = ? and revoked_at is null",
                Integer.class, personId);
    }

    private int tokenVersionOf(Long personId) {
        return jdbcTemplate.queryForObject("select token_version from person where id = ?", Integer.class, personId);
    }

    private void seedPasskey(Long ownerId, SoftwareAuthenticator device, String rpId, String deviceName) {
        byte[] handle = new byte[32];
        new SecureRandom().nextBytes(handle);
        jdbcTemplate.update("insert into person_passkey_handle (person_id, user_handle, created_at, last_password_login_at) values (?, ?, now(), now()) on conflict do nothing",
                ownerId, handle);
        jdbcTemplate.update("insert into person_passkey (person_id, rp_id, credential_id, public_key_cose, sign_count, device_name, created_at) values (?, ?, ?, ?, 5, ?, now())",
                ownerId, rpId, device.credentialId(), device.publicKeyCose(), deviceName);
    }

    private ResultActions signInWithPasskey(SoftwareAuthenticator device, Long ownerId, long signCount) throws Exception {
        MvcResult options = mockMvc.perform(post("/auth/passkey/login/options")).andExpect(status().isOk()).andReturn();
        String body = options.getResponse().getContentAsString();
        String challengeId = JsonPath.read(body, "$.challengeId");
        Map<String, Object> publicKey = JsonPath.read(body, "$.publicKey");
        byte[] handle = jdbcTemplate.queryForObject("select user_handle from person_passkey_handle where person_id = ?", byte[].class, ownerId);
        Map<String, Object> credential = device.authenticate(publicKey, ORIGIN, RP_ID, true, signCount, handle);
        return mockMvc.perform(post("/auth/passkey/login/verify").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("challengeId", challengeId, "credential", credential))));
    }

    private Person createPerson(String key, String dni, String roleName) {
        return new TransactionTemplate(transactionManager).execute(tx -> {
            Address address = new Address();
            entityManager.persist(address);
            Person person = new Person();
            person.setName("Persona");
            person.setLastname("Huellas");
            person.setUsername(PREFIX + key);
            person.setDni(dni);
            person.setEmail(PREFIX + key + "@example.com");
            person.setPassword(passwordEncoder.encode(PASSWORD));
            person.setAuthProvider(AuthProvider.LOCAL);
            person.setAddress(address);
            person.setStatus(StatusType.ACTIVE);
            person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
            entityManager.persist(person);
            return person;
        });
    }

    private Long createStudentRecord(Person person) {
        return new TransactionTemplate(transactionManager).execute(tx -> {
            Institution institution = new Institution();
            institution.setName("Instituto passkey admin");
            entityManager.persist(institution);
            Student record = new Student();
            record.setPerson(entityManager.find(Person.class, person.getId()));
            record.setInstitution(institution);
            record.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
            entityManager.persist(record);
            return record.getId();
        });
    }
}

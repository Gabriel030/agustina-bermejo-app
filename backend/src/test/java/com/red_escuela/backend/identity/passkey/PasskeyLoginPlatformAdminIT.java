package com.red_escuela.backend.identity.passkey;

import com.jayway.jsonpath.JsonPath;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.identity.specialist.TotpCodec;
import com.red_escuela.backend.identity.util.Base32;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.ApplicationTime;
import com.red_escuela.backend.shared.time.MutableClock;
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
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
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
        "app.mfa.platform-admin.required=true",
        "auth.rate-limit.passkey.capacity=1000"
})
class PasskeyLoginPlatformAdminIT extends AbstractIntegrationTest {

    private static final String RP_ID = "plataforma.example.edu.ar";
    private static final String ORIGIN = "https://" + RP_ID;
    private static final String USERNAME = "passkey.admin.user";
    private static final String OTHER_USERNAME = "passkey.admin.user.other";
    private static final String PASSWORD = "Correcta123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TotpCodec totpCodec;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RoleRepository roleRepository;

    private Long personId;
    private Long otherPersonId;
    private SoftwareAuthenticator authenticator;
    private SoftwareAuthenticator otherAuthenticator;

    @BeforeEach
    void createPeople() {
        cleanUp();
        personId = createPerson(USERNAME, "79990231");
        otherPersonId = createPerson(OTHER_USERNAME, "79990232");
        authenticator = SoftwareAuthenticator.withRandomCredentialId();
        otherAuthenticator = SoftwareAuthenticator.withRandomCredentialId();
        seedPasskey(personId, authenticator, 5);
        seedPasskey(otherPersonId, otherAuthenticator, 0);
    }

    @AfterEach
    void cleanUp() {
        MutableClock.INSTANCE.reset();
        for (String username : List.of(USERNAME, OTHER_USERNAME)) {
            String ids = "(select id from person where username = ?)";
            jdbcTemplate.update("delete from passkey_challenge where person_id in " + ids, username);
            jdbcTemplate.update("delete from person_passkey where person_id in " + ids, username);
            jdbcTemplate.update("delete from person_passkey_handle where person_id in " + ids, username);
            jdbcTemplate.update("delete from mfa_challenge where person_id in " + ids, username);
            jdbcTemplate.update("delete from person_mfa_recovery_code where person_id in " + ids, username);
            jdbcTemplate.update("delete from person_mfa where person_id in " + ids, username);
            jdbcTemplate.update("delete from refresh_token where person_id in " + ids, username);
            jdbcTemplate.update("delete from login_attempt where person_id in " + ids, username);
            jdbcTemplate.update("delete from audit_log where entity_type = 'PERSON' and action like 'PASSKEY_%' and entity_id in " + ids, username);
            jdbcTemplate.update("delete from person_role where person_id in " + ids, username);
            jdbcTemplate.update("delete from person where username = ?", username);
        }
        jdbcTemplate.update("delete from passkey_challenge where person_id is null");
        jdbcTemplate.update("delete from login_attempt where attempted_username = 'passkey'");
    }

    @Test
    void passkeyLoginAlwaysAsksCodeWhenRoleRequiresMfa() throws Exception {
        MvcResult asked = signInWithPasskey(authenticator, personId, 6)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andExpect(jsonPath("$.enrollmentRequired").value(true))
                .andReturn();

        assertThat(asked.getResponse().getHeader("Set-Cookie")).isNull();
        assertThat(jdbcTemplate.queryForObject("select password_verified from mfa_challenge where person_id = ?", Boolean.class, personId)).isFalse();
    }

    @Test
    void passkeyLoginSkipsMfaForRolesThatDoNotRequireIt() throws Exception {
        signInWithPasskey(otherAuthenticator, otherPersonId, 1).andExpect(status().isOk());
    }

    private String signInWithPassword(String username) throws Exception {
        MvcResult login = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}")).andReturn();
        assertThat(login.getResponse().getStatus()).isEqualTo(200);
        return "Bearer " + JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken");
    }

    private ResultActions signInWithPasskey(SoftwareAuthenticator device, Long ownerId, long signCount) throws Exception {
        return verifyWith(startLogin(), device, ownerId, signCount, true);
    }

    private ResultActions verifyWith(StartedLogin started, SoftwareAuthenticator device, Long ownerId, long signCount,
                                     boolean userVerified) throws Exception {
        return verify(started.challengeId(), device.authenticate(started.publicKey(), ORIGIN, RP_ID, userVerified, signCount, handleOf(ownerId)));
    }

    private ResultActions verify(String challengeId, Map<String, Object> credential) throws Exception {
        return mockMvc.perform(post("/auth/passkey/login/verify").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("challengeId", challengeId, "credential", credential))));
    }

    private StartedLogin startLogin() throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/passkey/login/options")).andExpect(status().isOk()).andReturn();
        String body = result.getResponse().getContentAsString();
        return new StartedLogin(JsonPath.read(body, "$.challengeId"), JsonPath.read(body, "$.publicKey"));
    }

    private record StartedLogin(String challengeId, Map<String, Object> publicKey) {
    }

    private byte[] handleOf(Long ownerId) {
        return jdbcTemplate.queryForObject("select user_handle from person_passkey_handle where person_id = ?", byte[].class, ownerId);
    }

    private long signCountOf(Long ownerId) {
        return jdbcTemplate.queryForObject("select sign_count from person_passkey where person_id = ?", Long.class, ownerId);
    }

    private LocalDateTime lastPasswordLoginOf(Long ownerId) {
        return jdbcTemplate.queryForObject("select last_password_login_at from person_passkey_handle where person_id = ?", LocalDateTime.class, ownerId);
    }

    private void seedPasskey(Long ownerId, SoftwareAuthenticator device, long signCount) {
        byte[] handle = new byte[32];
        new SecureRandom().nextBytes(handle);
        jdbcTemplate.update("insert into person_passkey_handle (person_id, user_handle, created_at, last_password_login_at) values (?, ?, now(), now())",
                ownerId, handle);
        jdbcTemplate.update("insert into person_passkey (person_id, rp_id, credential_id, public_key_cose, sign_count, device_name, created_at) values (?, ?, ?, ?, ?, 'Celular', now())",
                ownerId, RP_ID, device.credentialId(), device.publicKeyCose(), signCount);
    }

    private String enableTotp(String bearer) throws Exception {
        MvcResult started = mockMvc.perform(post("/me/mfa/enrollment/start").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"currentPassword\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn();
        String secret = JsonPath.read(started.getResponse().getContentAsString(), "$.secret");
        mockMvc.perform(post("/me/mfa/enrollment/confirm").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"" + codeFor(secret, 0) + "\"}"))
                .andExpect(status().isOk());
        return secret;
    }

    private String codeFor(String secret, int stepOffset) {
        long step = totpCodec.stepAt(ApplicationTime.instant().toEpochMilli()) + stepOffset;
        return totpCodec.codeAt(Base32.decode(secret), step);
    }

    private Long createPerson(String username, String dni) {
        return new TransactionTemplate(transactionManager).execute(status -> {
            Address address = new Address();
            entityManager.persist(address);
            Person person = new Person();
            person.setName("Persona");
            person.setLastname("Ingreso");
            person.setUsername(username);
            person.setDni(dni);
            person.setEmail(username + "@example.com");
            person.setPassword(passwordEncoder.encode(PASSWORD));
            person.setAuthProvider(AuthProvider.LOCAL);
            person.setAddress(address);
            person.setStatus(StatusType.ACTIVE);
            if (username.equals(USERNAME)) {
                person.getRoles().add(roleRepository.findByName("PLATFORM_ADMIN").orElseThrow());
            }
            entityManager.persist(person);
            return person.getId();
        });
    }
}

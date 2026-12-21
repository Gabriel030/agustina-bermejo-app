package com.red_escuela.backend.identity.passkey;

import com.jayway.jsonpath.JsonPath;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Person;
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
        "app.passkey.max-days-without-password=30",
        "auth.rate-limit.passkey.capacity=1000"
})
class PasskeyLoginIT extends AbstractIntegrationTest {

    private static final String RP_ID = "plataforma.example.edu.ar";
    private static final String ORIGIN = "https://" + RP_ID;
    private static final String USERNAME = "passkey.login.user";
    private static final String OTHER_USERNAME = "passkey.login.other";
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

    private Long personId;
    private Long otherPersonId;
    private SoftwareAuthenticator authenticator;
    private SoftwareAuthenticator otherAuthenticator;

    @BeforeEach
    void createPeople() {
        cleanUp();
        personId = createPerson(USERNAME, "79990201");
        otherPersonId = createPerson(OTHER_USERNAME, "79990202");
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
            jdbcTemplate.update("delete from person where username = ?", username);
        }
        jdbcTemplate.update("delete from passkey_challenge where person_id is null");
        jdbcTemplate.update("delete from login_attempt where attempted_username = 'passkey'");
    }

    @Test
    void loginWithValidAssertionIssuesTokensAndRefreshCookie() throws Exception {
        MvcResult result = signInWithPasskey(authenticator, personId, 6)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        assertThat(result.getResponse().getHeader("Set-Cookie")).contains("refresh_token=");
        Map<String, Object> stored = jdbcTemplate.queryForMap("select sign_count, last_used_at, suspect from person_passkey where person_id = ?", personId);
        assertThat(stored.get("sign_count")).isEqualTo(6L);
        assertThat(stored.get("last_used_at")).isNotNull();
        assertThat(stored.get("suspect")).isEqualTo(false);
        assertThat(jdbcTemplate.queryForObject("select count(*) from login_attempt where attempted_username = 'passkey' and successful = true and person_id = ?",
                Integer.class, personId)).isEqualTo(1);
        mockMvc.perform(get("/me/passkeys").header("Authorization", "Bearer " + JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].lastUsedAt").isNotEmpty());
    }

    @Test
    void optionsAreDiscoverableAndRequireUserVerification() throws Exception {
        mockMvc.perform(post("/auth/passkey/login/options"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.challengeId").isNotEmpty())
                .andExpect(jsonPath("$.publicKey.challenge").isNotEmpty())
                .andExpect(jsonPath("$.publicKey.rpId").value(RP_ID))
                .andExpect(jsonPath("$.publicKey.userVerification").value("required"))
                .andExpect(jsonPath("$.publicKey.allowCredentials").doesNotExist());
    }

    @Test
    void loginWithConsumedChallengeFails() throws Exception {
        StartedLogin started = startLogin();
        verifyWith(started, authenticator, personId, 6, true).andExpect(status().isOk());

        verifyWith(started, authenticator, personId, 7, true)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY"));
    }

    @Test
    void loginWithExpiredChallengeFails() throws Exception {
        StartedLogin started = startLogin();
        MutableClock.INSTANCE.advance(Duration.ofSeconds(121));

        verifyWith(started, authenticator, personId, 6, true)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY"));
    }

    @Test
    void loginWithChallengeOfAnotherRequestFails() throws Exception {
        StartedLogin first = startLogin();
        StartedLogin second = startLogin();

        verify(first.challengeId(), authenticator.authenticate(second.publicKey(), ORIGIN, RP_ID, true, 6, handleOf(personId)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY"));
    }

    @Test
    void loginWithUnknownCredentialReturnsGenericError() throws Exception {
        SoftwareAuthenticator stranger = SoftwareAuthenticator.withRandomCredentialId();

        signInWithPasskey(stranger, personId, 1)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY"));
    }

    @Test
    void loginRejectsUserHandleOfAnotherPerson() throws Exception {
        StartedLogin started = startLogin();

        verify(started.challengeId(), authenticator.authenticate(started.publicKey(), ORIGIN, RP_ID, true, 6, handleOf(otherPersonId)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY"));
        assertThat(signCountOf(personId)).isEqualTo(5L);
    }

    @Test
    void loginRejectsWrongOriginAndMissingUserVerification() throws Exception {
        StartedLogin first = startLogin();
        verify(first.challengeId(), authenticator.authenticate(first.publicKey(), "https://evil.example.com", RP_ID, true, 6, handleOf(personId)))
                .andExpect(status().isUnauthorized());
        StartedLogin second = startLogin();
        verifyWith(second, authenticator, personId, 6, false).andExpect(status().isUnauthorized());
        StartedLogin third = startLogin();
        verify(third.challengeId(), authenticator.authenticate(third.publicKey(), ORIGIN, "otro.example.com", true, 6, handleOf(personId)))
                .andExpect(status().isUnauthorized());

        assertThat(signCountOf(personId)).isEqualTo(5L);
    }

    @Test
    void signCountRegressionMarksPasskeySuspectAndRejects() throws Exception {
        signInWithPasskey(authenticator, personId, 5)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY"));

        assertThat(jdbcTemplate.queryForObject("select suspect from person_passkey where person_id = ?", Boolean.class, personId)).isTrue();
        assertThat(jdbcTemplate.queryForObject("select count(*) from audit_log where action = 'PASSKEY_SUSPECT_COUNTER' and entity_id = ?",
                Integer.class, personId)).isEqualTo(1);
        signInWithPasskey(authenticator, personId, 50)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY"));
        assertThat(signCountOf(personId)).isEqualTo(5L);
    }

    @Test
    void zeroSignCountOnBothSidesIsAccepted() throws Exception {
        signInWithPasskey(otherAuthenticator, otherPersonId, 0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());

        assertThat(jdbcTemplate.queryForObject("select suspect from person_passkey where person_id = ?", Boolean.class, otherPersonId)).isFalse();
    }

    @Test
    void loginForInactiveOrLockedPersonReturnsGenericError() throws Exception {
        jdbcTemplate.update("update person set status = 'INACTIVE' where id = ?", personId);
        signInWithPasskey(authenticator, personId, 6).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_PASSKEY"));

        jdbcTemplate.update("update person set status = 'ACTIVE', locked_until = ? where id = ?", LocalDateTime.now().plusMinutes(10), personId);
        signInWithPasskey(authenticator, personId, 7).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_PASSKEY"));

        jdbcTemplate.update("update person set locked_until = null where id = ?", personId);
        signInWithPasskey(authenticator, personId, 8).andExpect(status().isOk());
        assertThat(jdbcTemplate.queryForObject("select count(*) from login_attempt where attempted_username = 'passkey' and successful = false and person_id = ?",
                Integer.class, personId)).isEqualTo(2);
    }

    @Test
    void loginRejectedWhilePasswordChangeRequired() throws Exception {
        jdbcTemplate.update("update person set must_change_password = true where id = ?", personId);

        signInWithPasskey(authenticator, personId, 6)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY"));

        jdbcTemplate.update("update person set must_change_password = false where id = ?", personId);
        signInWithPasskey(authenticator, personId, 7).andExpect(status().isOk());
    }

    @Test
    void revokedPasskeyCannotLogIn() throws Exception {
        jdbcTemplate.update("update person_passkey set revoked_at = now() where person_id = ?", personId);

        signInWithPasskey(authenticator, personId, 6)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY"));
    }

    @Test
    void passkeyLoginSkipsMfaByDefault() throws Exception {
        enableTotp(signInWithPassword(USERNAME));

        signInWithPasskey(authenticator, personId, 6)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void passkeyLoginAsksCodeWhenPersonOptedIn() throws Exception {
        String secret = enableTotp(signInWithPassword(USERNAME));
        jdbcTemplate.update("update person_passkey_handle set require_mfa_code = true where person_id = ?", personId);

        MvcResult asked = signInWithPasskey(authenticator, personId, 6)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andExpect(jsonPath("$.enrollmentRequired").value(false))
                .andReturn();

        assertThat(asked.getResponse().getHeader("Set-Cookie")).isNull();
        String challenge = JsonPath.read(asked.getResponse().getContentAsString(), "$.challenge");
        mockMvc.perform(post("/auth/mfa/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challenge\":\"" + challenge + "\",\"code\":\"" + codeFor(secret, 1) + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void passkeyDoesNotDisableExistingTotp() throws Exception {
        enableTotp(signInWithPassword(USERNAME));

        signInWithPasskey(authenticator, personId, 6).andExpect(status().isOk());

        assertThat(jdbcTemplate.queryForObject("select count(*) from person_mfa where person_id = ? and confirmed_at is not null", Integer.class, personId)).isEqualTo(1);
        MvcResult password = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + USERNAME + "\",\"password\":\"" + PASSWORD + "\"}")).andReturn();
        assertThat(password.getResponse().getStatus()).isEqualTo(202);
    }

    @Test
    void passkeyStopsWorkingAfterMoreThanTheConfiguredDaysWithoutPassword() throws Exception {
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(2026, 12, 1, 10, 0));
        signInWithPassword(USERNAME);

        MutableClock.INSTANCE.advance(Duration.ofDays(30));
        signInWithPasskey(authenticator, personId, 6).andExpect(status().isOk());

        MutableClock.INSTANCE.advance(Duration.ofSeconds(1));
        signInWithPasskey(authenticator, personId, 7)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("PASSKEY_PASSWORD_REQUIRED"));

        assertThat(jdbcTemplate.queryForObject("select count(*) from person_passkey where person_id = ? and revoked_at is null", Integer.class, personId)).isEqualTo(1);
        assertThat(signCountOf(personId)).isEqualTo(7L);
    }

    @Test
    void passwordLoginRestartsThePasskeyWindow() throws Exception {
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(2026, 12, 1, 10, 0));
        signInWithPassword(USERNAME);
        MutableClock.INSTANCE.advance(Duration.ofDays(31));
        signInWithPasskey(authenticator, personId, 6).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("PASSKEY_PASSWORD_REQUIRED"));

        signInWithPassword(USERNAME);

        MutableClock.INSTANCE.advance(Duration.ofDays(29));
        signInWithPasskey(authenticator, personId, 7).andExpect(status().isOk());
    }

    @Test
    void passwordFollowedByMfaRestartsTheWindowOnlyOnceTheCodeIsAccepted() throws Exception {
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(2026, 12, 1, 10, 0));
        String secret = enableTotp(signInWithPassword(USERNAME));
        MutableClock.INSTANCE.advance(Duration.ofDays(20));

        MvcResult asked = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + USERNAME + "\",\"password\":\"" + PASSWORD + "\"}")).andExpect(status().isAccepted()).andReturn();
        assertThat(lastPasswordLoginOf(personId)).isEqualTo(LocalDateTime.of(2026, 12, 1, 10, 0));

        String challenge = JsonPath.read(asked.getResponse().getContentAsString(), "$.challenge");
        mockMvc.perform(post("/auth/mfa/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challenge\":\"" + challenge + "\",\"code\":\"" + codeFor(secret, 1) + "\"}"))
                .andExpect(status().isOk());

        assertThat(lastPasswordLoginOf(personId)).isEqualTo(LocalDateTime.of(2026, 12, 21, 10, 0));
    }

    @Test
    void passkeyPlusMfaDoesNotRestartThePasswordWindow() throws Exception {
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(2026, 12, 1, 10, 0));
        String secret = enableTotp(signInWithPassword(USERNAME));
        jdbcTemplate.update("update person_passkey_handle set require_mfa_code = true where person_id = ?", personId);
        MutableClock.INSTANCE.advance(Duration.ofDays(20));

        MvcResult asked = signInWithPasskey(authenticator, personId, 6).andExpect(status().isAccepted()).andReturn();
        String challenge = JsonPath.read(asked.getResponse().getContentAsString(), "$.challenge");
        mockMvc.perform(post("/auth/mfa/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challenge\":\"" + challenge + "\",\"code\":\"" + codeFor(secret, 1) + "\"}"))
                .andExpect(status().isOk());

        assertThat(lastPasswordLoginOf(personId)).isEqualTo(LocalDateTime.of(2026, 12, 1, 10, 0));
    }

    @Test
    void listExposesWhenThePasswordWillBeRequired() throws Exception {
        String bearer = signInWithPassword(USERNAME);

        MvcResult listed = mockMvc.perform(get("/me/passkeys").header("Authorization", bearer)).andExpect(status().isOk()).andReturn();

        assertThat(LocalDateTime.parse(JsonPath.<String>read(listed.getResponse().getContentAsString(), "$.expiresAt")))
                .isEqualTo(lastPasswordLoginOf(personId).plusDays(30));
    }

    @Test
    void noExpiryForAccountsWithoutPassword() throws Exception {
        jdbcTemplate.update("update person set password = null where id = ?", personId);
        jdbcTemplate.update("update person_passkey_handle set last_password_login_at = now() - interval '400 days' where person_id = ?", personId);

        signInWithPasskey(authenticator, personId, 6).andExpect(status().isOk());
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
            entityManager.persist(person);
            return person.getId();
        });
    }
}

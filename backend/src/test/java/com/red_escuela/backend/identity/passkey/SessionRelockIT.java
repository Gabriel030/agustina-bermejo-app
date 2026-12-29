package com.red_escuela.backend.identity.passkey;

import com.jayway.jsonpath.JsonPath;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.ApplicationTime;
import com.red_escuela.backend.shared.time.MutableClock;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import jakarta.servlet.http.Cookie;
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
import java.sql.Timestamp;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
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
        "auth.rate-limit.passkey.capacity=1000",
        "auth.rate-limit.login.capacity=1000"
})
class SessionRelockIT extends AbstractIntegrationTest {

    private static final String RP_ID = "plataforma.example.edu.ar";
    private static final String ORIGIN = "https://" + RP_ID;
    private static final String USERNAME = "relock.user";
    private static final String OTHER_USERNAME = "relock.other";
    private static final String PASSWORD = "Correcta123";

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
    private ObjectMapper objectMapper;

    private Long personId;
    private Long otherPersonId;
    private SoftwareAuthenticator authenticator;
    private SoftwareAuthenticator otherAuthenticator;

    @BeforeEach
    void createPeople() {
        cleanUp();
        personId = createPerson(USERNAME, "79990301");
        otherPersonId = createPerson(OTHER_USERNAME, "79990302");
        authenticator = SoftwareAuthenticator.withRandomCredentialId();
        otherAuthenticator = SoftwareAuthenticator.withRandomCredentialId();
        seedPasskey(personId, authenticator, 0);
    }

    @AfterEach
    void cleanUp() {
        MutableClock.INSTANCE.reset();
        for (String username : List.of(USERNAME, OTHER_USERNAME)) {
            String ids = "(select id from person where username = ?)";
            jdbcTemplate.update("delete from passkey_challenge where person_id in " + ids, username);
            jdbcTemplate.update("delete from person_passkey where person_id in " + ids, username);
            jdbcTemplate.update("delete from person_passkey_handle where person_id in " + ids, username);
            jdbcTemplate.update("delete from refresh_token where person_id in " + ids, username);
            jdbcTemplate.update("delete from login_attempt where person_id in " + ids, username);
            jdbcTemplate.update("delete from audit_log where entity_type = 'PERSON' and action = 'SESSION_UNLOCKED' and entity_id in " + ids, username);
            jdbcTemplate.update("delete from person where username = ?", username);
        }
        jdbcTemplate.update("delete from passkey_challenge where person_id is null");
    }

    @Test
    void refreshWithinIdleLimitKeepsWorkingAndReportsRelock() throws Exception {
        Cookie cookie = signIn(USERNAME);
        MutableClock.INSTANCE.advance(Duration.ofMinutes(29));

        refresh(cookie).andExpect(status().isOk()).andExpect(jsonPath("$.relockEnabled").value(true));
    }

    @Test
    void refreshAfterIdleLimitIsLockedAndDoesNotRotate() throws Exception {
        Cookie cookie = signIn(USERNAME);
        MutableClock.INSTANCE.advance(Duration.ofMinutes(31));

        refresh(cookie).andExpect(status().isLocked()).andExpect(jsonPath("$.code").value("SESSION_LOCKED"));
        refresh(cookie).andExpect(status().isLocked());
        assertThat(activeTokensOf(personId)).isEqualTo(1);
    }

    @Test
    void personWithoutPasskeyIsNeverLocked() throws Exception {
        Cookie cookie = signIn(OTHER_USERNAME);
        lock(cookie);
        MutableClock.INSTANCE.advance(Duration.ofHours(48));

        refresh(cookie).andExpect(status().isOk()).andExpect(jsonPath("$.relockEnabled").value(false));
    }

    @Test
    void explicitLockBlocksRefreshImmediately() throws Exception {
        Cookie cookie = signIn(USERNAME);
        lock(cookie);

        refresh(cookie).andExpect(status().isLocked());
    }

    @Test
    void unlockWithPasswordIssuesNewSessionAndAudits() throws Exception {
        Cookie cookie = signIn(USERNAME);
        lock(cookie);

        Cookie renewed = unlock(cookie, Map.of("password", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn().getResponse().getCookie("refresh_token");

        refresh(renewed).andExpect(status().isOk());
        assertThat(jdbcTemplate.queryForObject("select count(*) from audit_log where action = 'SESSION_UNLOCKED' and entity_id = ?",
                Integer.class, personId)).isEqualTo(1);
    }

    @Test
    void unlockWithWrongPasswordCountsAttemptsAndStaysLocked() throws Exception {
        Cookie cookie = signIn(USERNAME);
        lock(cookie);

        unlock(cookie, Map.of("password", "Incorrecta1")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));

        assertThat(jdbcTemplate.queryForObject("select failed_login_attempts from person where id = ?", Integer.class, personId))
                .isEqualTo(1);
        refresh(cookie).andExpect(status().isLocked());
    }

    @Test
    void unlockWithOwnPasskeyWorksWithoutAnyOtherFactor() throws Exception {
        Cookie cookie = signIn(USERNAME);
        lock(cookie);

        unlockWithPasskey(cookie, authenticator, personId).andExpect(status().isOk());
    }

    @Test
    void unlockRejectsPasskeyOfAnotherPerson() throws Exception {
        seedPasskey(otherPersonId, otherAuthenticator, 0);
        Cookie cookie = signIn(USERNAME);
        lock(cookie);

        unlockWithPasskey(cookie, otherAuthenticator, otherPersonId).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY"));
        refresh(cookie).andExpect(status().isLocked());
    }

    @Test
    void lockedOutAccountCannotUnlockEvenWithTheRightPassword() throws Exception {
        Cookie cookie = signIn(USERNAME);
        lock(cookie);
        jdbcTemplate.update("update person set locked_until = ? where id = ?",
                Timestamp.valueOf(ApplicationTime.now().plusMinutes(10)), personId);

        unlock(cookie, Map.of("password", PASSWORD)).andExpect(status().isUnauthorized());
        refresh(cookie).andExpect(status().isLocked());
    }

    @Test
    void lockedOutAccountCannotUnlockWithItsOwnPasskey() throws Exception {
        Cookie cookie = signIn(USERNAME);
        lock(cookie);
        jdbcTemplate.update("update person set locked_until = ? where id = ?",
                Timestamp.valueOf(ApplicationTime.now().plusMinutes(10)), personId);

        unlockWithPasskey(cookie, authenticator, personId).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        refresh(cookie).andExpect(status().isLocked());
    }

    @Test
    void unlockWithPasskeyWithoutUserVerificationIsRejected() throws Exception {
        Cookie cookie = signIn(USERNAME);
        lock(cookie);

        unlockWithPasskey(cookie, authenticator, personId, false).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY"));
        refresh(cookie).andExpect(status().isLocked());
    }

    @Test
    void unlockedCookieCannotBeUsedToUnlockAgain() throws Exception {
        Cookie cookie = signIn(USERNAME);
        lock(cookie);
        unlock(cookie, Map.of("password", PASSWORD)).andExpect(status().isOk());

        unlock(cookie, Map.of("password", PASSWORD)).andExpect(status().isUnauthorized());
    }

    @Test
    void unlockWithoutCookieIsRejected() throws Exception {
        mockMvc.perform(post("/auth/unlock").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    private Cookie signIn(String username) throws Exception {
        MvcResult login = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}")).andReturn();
        assertThat(login.getResponse().getStatus()).isEqualTo(200);
        return login.getResponse().getCookie("refresh_token");
    }

    private ResultActions refresh(Cookie cookie) throws Exception {
        return mockMvc.perform(post("/auth/refresh").cookie(cookie).header("X-Requested-With", "fetch"));
    }

    private void lock(Cookie cookie) throws Exception {
        mockMvc.perform(post("/auth/lock").cookie(cookie).header("X-Requested-With", "fetch"))
                .andExpect(status().isNoContent());
    }

    private ResultActions unlock(Cookie cookie, Map<String, Object> body) throws Exception {
        return mockMvc.perform(post("/auth/unlock").cookie(cookie).header("X-Requested-With", "fetch")
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)));
    }

    private ResultActions unlockWithPasskey(Cookie cookie, SoftwareAuthenticator device, Long ownerId) throws Exception {
        return unlockWithPasskey(cookie, device, ownerId, true);
    }

    private ResultActions unlockWithPasskey(Cookie cookie, SoftwareAuthenticator device, Long ownerId,
                                            boolean userVerified) throws Exception {
        String options = mockMvc.perform(post("/auth/passkey/login/options")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Map<String, Object> publicKey = JsonPath.read(options, "$.publicKey");
        byte[] handle = jdbcTemplate.queryForObject("select user_handle from person_passkey_handle where person_id = ?", byte[].class, ownerId);
        return unlock(cookie, Map.of("challengeId", JsonPath.<String>read(options, "$.challengeId"),
                "credential", device.authenticate(publicKey, ORIGIN, RP_ID, userVerified, 1, handle)));
    }

    private int activeTokensOf(Long ownerId) {
        return jdbcTemplate.queryForObject("select count(*) from refresh_token where person_id = ? and revoked = false", Integer.class, ownerId);
    }

    private void seedPasskey(Long ownerId, SoftwareAuthenticator device, long signCount) {
        byte[] handle = new byte[32];
        new SecureRandom().nextBytes(handle);
        jdbcTemplate.update("insert into person_passkey_handle (person_id, user_handle, created_at, last_password_login_at) values (?, ?, now(), now())",
                ownerId, handle);
        jdbcTemplate.update("insert into person_passkey (person_id, rp_id, credential_id, public_key_cose, sign_count, device_name, created_at) values (?, ?, ?, ?, ?, 'Celular', now())",
                ownerId, RP_ID, device.credentialId(), device.publicKeyCose(), signCount);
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

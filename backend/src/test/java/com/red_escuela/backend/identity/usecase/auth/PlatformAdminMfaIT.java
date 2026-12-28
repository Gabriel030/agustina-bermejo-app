package com.red_escuela.backend.identity.usecase.auth;

import com.jayway.jsonpath.JsonPath;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.identity.specialist.TotpCodec;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import com.red_escuela.backend.identity.util.Base32;
import com.red_escuela.backend.shared.time.ApplicationTime;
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

import java.util.List;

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
class PlatformAdminMfaIT extends AbstractIntegrationTest {

    private static final String USERNAME = "mfa.platform.admin";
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
    private RoleRepository roleRepository;

    @BeforeEach
    void createPlatformAdmin() {
        cleanUp();
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            Address address = new Address();
            entityManager.persist(address);
            Person person = new Person();
            person.setName("Plataforma");
            person.setLastname("Admin");
            person.setUsername(USERNAME);
            person.setDni("79990099");
            person.setEmail(USERNAME + "@example.com");
            person.setPassword(passwordEncoder.encode(PASSWORD));
            person.setAuthProvider(AuthProvider.LOCAL);
            person.setAddress(address);
            person.setStatus(StatusType.ACTIVE);
            person.getRoles().add(roleRepository.findByName("PLATFORM_ADMIN").orElseThrow());
            entityManager.persist(person);
        });
    }

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("delete from mfa_challenge where person_id in (select id from person where username = ?)", USERNAME);
        jdbcTemplate.update("delete from person_mfa_recovery_code where person_id in (select id from person where username = ?)", USERNAME);
        jdbcTemplate.update("delete from person_mfa where person_id in (select id from person where username = ?)", USERNAME);
        jdbcTemplate.update("delete from refresh_token where person_id in (select id from person where username = ?)", USERNAME);
        jdbcTemplate.update("delete from login_attempt where attempted_username = ?", USERNAME);
        jdbcTemplate.update("delete from person_role where person_id in (select id from person where username = ?)", USERNAME);
        jdbcTemplate.update("delete from person where username = ?", USERNAME);
    }

    @Test
    void passwordAloneNeverIssuesTokensForThePlatformAdmin() throws Exception {
        MvcResult login = login();

        assertThat(login.getResponse().getStatus()).isEqualTo(202);
        assertThat(login.getResponse().getContentAsString()).doesNotContain("accessToken");
        assertThat(login.getResponse().getHeader("Set-Cookie")).isNull();
        assertThat(JsonPath.<Boolean>read(login.getResponse().getContentAsString(), "$.enrollmentRequired")).isTrue();
    }

    @Test
    void enrollmentIssuesTokensAndTenSingleUseRecoveryCodes() throws Exception {
        String challenge = challengeOf(login());
        String secret = startEnrollment(challenge);

        MvcResult confirmed = mockMvc.perform(post("/auth/mfa/enrollment/confirm").contentType(MediaType.APPLICATION_JSON)
                        .content(json(challenge, codeFor(secret, 0))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.recoveryCodes.length()").value(10))
                .andReturn();

        assertThat(confirmed.getResponse().getHeader("Set-Cookie")).isNotNull();
        List<String> recoveryCodes = JsonPath.read(confirmed.getResponse().getContentAsString(), "$.recoveryCodes");
        assertThat(jdbcTemplate.queryForObject("select count(*) from person_mfa_recovery_code", Integer.class)).isGreaterThanOrEqualTo(10);
        assertThat(jdbcTemplate.queryForObject("select secret_ciphertext from person_mfa", String.class)).doesNotContain(secret);

        String secondChallenge = challengeOf(login());
        verify(secondChallenge, recoveryCodes.get(0)).andExpect(status().isOk()).andExpect(jsonPath("$.remainingRecoveryCodes").value(9));
        String thirdChallenge = challengeOf(login());
        verify(thirdChallenge, recoveryCodes.get(0)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_MFA_CODE"));
    }

    @Test
    void aTotpCodeCannotBeReplayedNorAnOlderOneReused() throws Exception {
        String secret = enroll();
        String code = codeFor(secret, 1);

        verify(challengeOf(login()), code).andExpect(status().isOk());
        verify(challengeOf(login()), code).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_MFA_CODE"));
        verify(challengeOf(login()), codeFor(secret, 0)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_MFA_CODE"));
    }

    @Test
    void aChallengeDiesAfterTooManyWrongCodes() throws Exception {
        String secret = enroll();
        String challenge = challengeOf(login());

        for (int attempt = 0; attempt < 5; attempt++) {
            verify(challenge, "000000").andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_MFA_CODE"));
        }

        verify(challenge, codeFor(secret, 1)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_MFA_CHALLENGE"));
    }

    @Test
    void theAccountLocksAfterTooManyWrongCodesAcrossChallenges() throws Exception {
        String secret = enroll();

        for (int round = 0; round < 2; round++) {
            String challenge = challengeOf(login());
            for (int attempt = 0; attempt < 5; attempt++) {
                verify(challenge, "000000").andExpect(status().isUnauthorized());
            }
        }

        verify(challengeOf(login()), codeFor(secret, 1))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("MFA_TEMPORARILY_LOCKED"));
    }

    @Test
    void unknownAndExpiredChallengesAreIndistinguishable() throws Exception {
        enroll();
        String expired = challengeOf(login());
        jdbcTemplate.update("update mfa_challenge set expires_at = ?", ApplicationTime.now().minusMinutes(1));

        verify("unknown-challenge", "123456").andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_MFA_CHALLENGE"));
        verify(expired, "123456").andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_MFA_CHALLENGE"));
    }

    @Test
    void enrollmentCannotBeRestartedOnceConfirmed() throws Exception {
        enroll();

        mockMvc.perform(post("/auth/mfa/enrollment/start").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challenge\":\"" + challengeOf(login()) + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_MFA_CHALLENGE"));
    }

    @Test
    void theAdminSeesTheStatusAndCanRegenerateRecoveryCodesWithATotpCode() throws Exception {
        String challenge = challengeOf(login());
        String secret = startEnrollment(challenge);
        MvcResult confirmed = mockMvc.perform(post("/auth/mfa/enrollment/confirm").contentType(MediaType.APPLICATION_JSON)
                        .content(json(challenge, codeFor(secret, 0))))
                .andExpect(status().isOk()).andReturn();
        String bearer = "Bearer " + JsonPath.read(confirmed.getResponse().getContentAsString(), "$.accessToken");

        mockMvc.perform(get("/me/mfa").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.required").value(true))
                .andExpect(jsonPath("$.remainingRecoveryCodes").value(10));
        mockMvc.perform(post("/me/mfa/recovery-codes/regenerate").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"000000\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MFA_CODE_REJECTED"));
        mockMvc.perform(post("/me/mfa/recovery-codes/regenerate").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"" + codeFor(secret, 1) + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recoveryCodes.length()").value(10));
    }

    @Test
    void thePlatformAdminCannotDisableTheSecondFactor() throws Exception {
        String challenge = challengeOf(login());
        String secret = startEnrollment(challenge);
        MvcResult confirmed = mockMvc.perform(post("/auth/mfa/enrollment/confirm").contentType(MediaType.APPLICATION_JSON)
                        .content(json(challenge, codeFor(secret, 0))))
                .andExpect(status().isOk()).andReturn();
        String bearer = "Bearer " + JsonPath.read(confirmed.getResponse().getContentAsString(), "$.accessToken");

        mockMvc.perform(post("/me/mfa/disable").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"" + PASSWORD + "\",\"code\":\"" + codeFor(secret, 1) + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MFA_REQUIRED_BY_ROLE"));
    }

    @Test
    void theMfaEndpointsOfTheAdminRequireAnAuthenticatedPlatformAdmin() throws Exception {
        mockMvc.perform(get("/me/mfa")).andExpect(status().isUnauthorized());
    }

    private String enroll() throws Exception {
        String challenge = challengeOf(login());
        String secret = startEnrollment(challenge);
        mockMvc.perform(post("/auth/mfa/enrollment/confirm").contentType(MediaType.APPLICATION_JSON)
                        .content(json(challenge, codeFor(secret, 0))))
                .andExpect(status().isOk());
        return secret;
    }

    private String startEnrollment(String challenge) throws Exception {
        MvcResult started = mockMvc.perform(post("/auth/mfa/enrollment/start").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challenge\":\"" + challenge + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provisioningUri").value(org.hamcrest.Matchers.startsWith("otpauth://totp/")))
                .andReturn();
        return JsonPath.read(started.getResponse().getContentAsString(), "$.secret");
    }

    private MvcResult login() throws Exception {
        return mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + USERNAME + "\",\"password\":\"" + PASSWORD + "\"}")).andReturn();
    }

    private String challengeOf(MvcResult login) throws Exception {
        assertThat(login.getResponse().getStatus()).isEqualTo(202);
        return JsonPath.read(login.getResponse().getContentAsString(), "$.challenge");
    }

    private org.springframework.test.web.servlet.ResultActions verify(String challenge, String code) throws Exception {
        return mockMvc.perform(post("/auth/mfa/verify").contentType(MediaType.APPLICATION_JSON).content(json(challenge, code)));
    }

    private String codeFor(String secret, int stepOffset) {
        long step = totpCodec.stepAt(ApplicationTime.instant().toEpochMilli()) + stepOffset;
        return totpCodec.codeAt(Base32.decode(secret), step);
    }

    private String json(String challenge, String code) {
        return "{\"challenge\":\"" + challenge + "\",\"code\":\"" + code + "\"}";
    }
}

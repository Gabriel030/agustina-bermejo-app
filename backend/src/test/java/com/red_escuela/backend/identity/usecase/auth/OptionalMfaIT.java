package com.red_escuela.backend.identity.usecase.auth;

import com.jayway.jsonpath.JsonPath;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.specialist.TotpCodec;
import com.red_escuela.backend.identity.util.Base32;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.ApplicationTime;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OptionalMfaIT extends AbstractIntegrationTest {

    private static final String USERNAME = "mfa.optional.user";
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

    @BeforeEach
    void createUser() {
        cleanUp();
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            Address address = new Address();
            entityManager.persist(address);
            Person person = new Person();
            person.setName("Persona");
            person.setLastname("Opcional");
            person.setUsername(USERNAME);
            person.setDni("79990098");
            person.setEmail(USERNAME + "@example.com");
            person.setPassword(passwordEncoder.encode(PASSWORD));
            person.setAuthProvider(AuthProvider.LOCAL);
            person.setAddress(address);
            person.setStatus(StatusType.ACTIVE);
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
        jdbcTemplate.update("delete from person where username = ?", USERNAME);
    }

    @Test
    void anyoneCanTurnOnTheSecondFactorAndThenTheLoginAsksForIt() throws Exception {
        String bearer = signIn();
        mockMvc.perform(get("/me/mfa").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.required").value(false))
                .andExpect(jsonPath("$.enabled").value(false));

        String secret = enable(bearer);

        mockMvc.perform(get("/me/mfa").header("Authorization", bearer)).andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.remainingRecoveryCodes").value(10));
        MvcResult second = login();
        assertThat(second.getResponse().getStatus()).isEqualTo(202);
        String challenge = JsonPath.read(second.getResponse().getContentAsString(), "$.challenge");
        mockMvc.perform(post("/auth/mfa/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challenge\":\"" + challenge + "\",\"code\":\"" + codeFor(secret, 1) + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void turningItOffNeedsThePasswordAndACurrentCodeAndRestoresThePlainLogin() throws Exception {
        String bearer = signIn();
        String secret = enable(bearer);

        mockMvc.perform(post("/me/mfa/disable").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"" + PASSWORD + "\",\"code\":\"000000\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MFA_CODE_REJECTED"));
        mockMvc.perform(post("/me/mfa/disable").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Incorrecta1\",\"code\":\"" + codeFor(secret, 1) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CURRENT_PASSWORD"));
        mockMvc.perform(post("/me/mfa/disable").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"" + PASSWORD + "\",\"code\":\"" + codeFor(secret, 1) + "\"}"))
                .andExpect(status().isNoContent());

        assertThat(login().getResponse().getStatus()).isEqualTo(200);
        assertThat(jdbcTemplate.queryForObject("select count(*) from person_mfa", Integer.class)).isZero();
    }

    @Test
    void startingTheEnrollmentWithAWrongPasswordIsRejected() throws Exception {
        String bearer = signIn();

        mockMvc.perform(post("/me/mfa/enrollment/start").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Incorrecta1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CURRENT_PASSWORD"));
    }

    @Test
    void turningItOnTwiceIsAConflict() throws Exception {
        String bearer = signIn();
        enable(bearer);

        mockMvc.perform(post("/me/mfa/enrollment/start").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MFA_ALREADY_ENABLED"));
    }

    private String enable(String bearer) throws Exception {
        MvcResult started = mockMvc.perform(post("/me/mfa/enrollment/start").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"currentPassword\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn();
        String secret = JsonPath.read(started.getResponse().getContentAsString(), "$.secret");
        mockMvc.perform(post("/me/mfa/enrollment/confirm").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"" + codeFor(secret, 0) + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recoveryCodes.length()").value(10));
        return secret;
    }

    private String signIn() throws Exception {
        MvcResult login = login();
        assertThat(login.getResponse().getStatus()).isEqualTo(200);
        return "Bearer " + JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken");
    }

    private MvcResult login() throws Exception {
        return mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + USERNAME + "\",\"password\":\"" + PASSWORD + "\"}")).andReturn();
    }

    private String codeFor(String secret, int stepOffset) {
        long step = totpCodec.stepAt(ApplicationTime.instant().toEpochMilli()) + stepOffset;
        return totpCodec.codeAt(Base32.decode(secret), step);
    }
}

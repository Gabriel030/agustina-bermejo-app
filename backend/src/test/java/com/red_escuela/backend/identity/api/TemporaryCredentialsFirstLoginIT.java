package com.red_escuela.backend.identity.api;

import com.jayway.jsonpath.JsonPath;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.exception.TemporaryCredentialsEmailMissingException;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.mail.EmailService;
import com.red_escuela.backend.shared.mail.MailRecipient;
import com.red_escuela.backend.testsupport.SharedMockBeans;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@SharedMockBeans
class TemporaryCredentialsFirstLoginIT extends AbstractIntegrationTest {

    private static final String USERNAME = "temporary.credentials.user";
    private static final String EMAIL = USERNAME + "@example.com";
    private static final String NEW_PASSWORD = "ClaveNueva2026";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private TemporaryCredentialsIssuer temporaryCredentialsIssuer;

    @Autowired
    private EmailService emailService;

    @Value("${auth.lockout.max-attempts}")
    private int lockoutMaxAttempts;

    private Long personId;

    @BeforeEach
    void createPersonWithoutPassword() {
        cleanUp();
        personId = new TransactionTemplate(transactionManager).execute(status -> {
            Address address = new Address();
            entityManager.persist(address);
            Person person = new Person();
            person.setName("Persona");
            person.setLastname("Temporal");
            person.setUsername(USERNAME);
            person.setDni("79990077");
            person.setEmail(EMAIL);
            person.setAuthProvider(AuthProvider.LOCAL);
            person.setAddress(address);
            person.setStatus(StatusType.ACTIVE);
            entityManager.persist(person);
            return person.getId();
        });
    }

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("delete from refresh_token where person_id in (select id from person where username = ?)", USERNAME);
        jdbcTemplate.update("delete from login_attempt where attempted_username = ?", USERNAME);
        jdbcTemplate.update("delete from audit_log where action = 'TEMPORARY_CREDENTIALS_ISSUED' and entity_id in (select id from person where username = ?)", USERNAME);
        jdbcTemplate.update("delete from person where username = ?", USERNAME);
    }

    @Test
    void createdAccessGoesFromTemporaryPasswordToForcedChangeToNormalAccess() throws Exception {
        String temporaryPassword = issueAndCapturePassword();

        MvcResult firstLogin = login(USERNAME, temporaryPassword);
        assertThat(firstLogin.getResponse().getStatus()).isEqualTo(200);
        assertThat((Boolean) JsonPath.read(firstLogin.getResponse().getContentAsString(), "$.mustChangePassword")).isTrue();
        String blockedBearer = bearerOf(firstLogin);

        mockMvc.perform(get("/me").header("Authorization", blockedBearer)).andExpect(status().isOk());
        mockMvc.perform(get("/me/permissions").header("Authorization", blockedBearer))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
        mockMvc.perform(get("/students").header("Authorization", blockedBearer))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));

        changePassword(blockedBearer, "WrongCurrent123", NEW_PASSWORD).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CURRENT_PASSWORD"));
        changePassword(blockedBearer, temporaryPassword, temporaryPassword).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("NEW_PASSWORD_SAME_AS_CURRENT"));
        changePassword(blockedBearer, temporaryPassword, "corta").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PASSWORD_POLICY"));
        assertThat(mustChangePasswordInDatabase()).isTrue();

        changePassword(blockedBearer, temporaryPassword, NEW_PASSWORD).andExpect(status().isNoContent());
        assertThat(mustChangePasswordInDatabase()).isFalse();

        mockMvc.perform(get("/me").header("Authorization", blockedBearer)).andExpect(status().isUnauthorized());
        assertThat(login(USERNAME, temporaryPassword).getResponse().getStatus()).isEqualTo(401);

        MvcResult normalLogin = login(USERNAME, NEW_PASSWORD);
        assertThat(normalLogin.getResponse().getStatus()).isEqualTo(200);
        assertThat((Boolean) JsonPath.read(normalLogin.getResponse().getContentAsString(), "$.mustChangePassword")).isFalse();
        String normalBearer = bearerOf(normalLogin);
        assertThat(mockMvc.perform(get("/me/permissions").header("Authorization", normalBearer)).andReturn()
                .getResponse().getContentAsString()).doesNotContain("PASSWORD_CHANGE_REQUIRED");
    }

    @Test
    void exactlyOneEmailIsSentAndItCarriesTheLoginLinkAndThePassword() {
        temporaryCredentialsIssuer.issueTemporaryCredentials(personId);

        ArgumentCaptor<MailRecipient> recipient = ArgumentCaptor.forClass(MailRecipient.class);
        ArgumentCaptor<String> loginLink = ArgumentCaptor.forClass(String.class);
        verify(emailService, times(1)).sendTemporaryCredentials(recipient.capture(), anyString(), loginLink.capture(), anyString(), anyLong());
        verify(emailService, never()).sendPasswordResetCode(any(), anyString(), anyString());
        verify(emailService, never()).sendEmailVerification(any(), anyString(), anyString());
        assertThat(recipient.getValue().email()).isEqualTo(EMAIL);
        assertThat(loginLink.getValue()).endsWith("/login").doesNotContain("//login");
    }

    @Test
    void thePasswordIsStoredOnlyAsAHashAndNeverInTheAuditTrail() {
        String temporaryPassword = issueAndCapturePassword();

        String stored = jdbcTemplate.queryForObject("select password from person where id = ?", String.class, personId);
        assertThat(stored).isNotEqualTo(temporaryPassword).startsWith("$2");
        Integer auditRows = jdbcTemplate.queryForObject(
                "select count(*) from audit_log where action = 'TEMPORARY_CREDENTIALS_ISSUED' and entity_id = ?", Integer.class, personId);
        assertThat(auditRows).isEqualTo(1);
        Integer leaks = jdbcTemplate.queryForObject(
                "select count(*) from audit_log where entity_id = ? and (coalesce(before_value, '') || coalesce(after_value, '') || coalesce(reason, '')) like ?",
                Integer.class, personId, "%" + temporaryPassword + "%");
        assertThat(leaks).isZero();
    }

    @Test
    void issuingAgainInvalidatesThePreviousTemporaryPassword() throws Exception {
        String first = issueAndCapturePassword();
        org.mockito.Mockito.reset(emailService);
        String second = issueAndCapturePassword();

        assertThat(second).isNotEqualTo(first);
        assertThat(login(USERNAME, first).getResponse().getStatus()).isEqualTo(401);
        assertThat(login(USERNAME, second).getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void repeatedWrongPasswordsLockTheAccountEvenForTheCorrectTemporaryPassword() throws Exception {
        String temporaryPassword = issueAndCapturePassword();

        for (int attempt = 0; attempt < lockoutMaxAttempts; attempt++) {
            assertThat(login(USERNAME, "Incorrecta" + attempt).getResponse().getStatus()).isEqualTo(401);
        }

        assertThat(login(USERNAME, temporaryPassword).getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void personWithoutEmailCannotReceiveTemporaryCredentials() {
        jdbcTemplate.update("update person set email = null where id = ?", personId);

        assertThatThrownBy(() -> temporaryCredentialsIssuer.issueTemporaryCredentials(personId))
                .isInstanceOf(TemporaryCredentialsEmailMissingException.class);
        verify(emailService, never()).sendTemporaryCredentials(any(), anyString(), anyString(), anyString(), anyLong());
        assertThat(jdbcTemplate.queryForObject("select password from person where id = ?", String.class, personId)).isNull();
    }

    @Test
    void temporaryPasswordExpiresAfterTwentyFourHours() {
        temporaryCredentialsIssuer.issueTemporaryCredentials(personId);

        java.time.LocalDateTime expiresAt = jdbcTemplate.queryForObject(
                "select temporary_password_expires_at from person where id = ?", java.time.LocalDateTime.class, personId);
        assertThat(expiresAt).isBetween(java.time.LocalDateTime.now().plusHours(23), java.time.LocalDateTime.now().plusHours(25));
    }

    @Test
    void expiredTemporaryPasswordCannotLogInAndTheAccessStaysPending() throws Exception {
        String temporaryPassword = issueAndCapturePassword();
        jdbcTemplate.update("update person set temporary_password_expires_at = ? where id = ?",
                java.time.LocalDateTime.now().minusMinutes(1), personId);

        MvcResult expired = login(USERNAME, temporaryPassword);

        assertThat(expired.getResponse().getStatus()).isEqualTo(401);
        assertThat((String) JsonPath.read(expired.getResponse().getContentAsString(), "$.code")).isEqualTo("TEMPORARY_PASSWORD_EXPIRED");
        assertThat(mustChangePasswordInDatabase()).isTrue();
    }

    @Test
    void reissuingAfterExpiryGivesAWorkingTemporaryPassword() throws Exception {
        temporaryCredentialsIssuer.issueTemporaryCredentials(personId);
        jdbcTemplate.update("update person set temporary_password_expires_at = ? where id = ?",
                java.time.LocalDateTime.now().minusMinutes(1), personId);

        org.mockito.Mockito.clearInvocations(emailService);
        String reissued = issueAndCapturePassword();

        assertThat(login(USERNAME, reissued).getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void changingThePasswordClearsTheExpiry() throws Exception {
        String temporaryPassword = issueAndCapturePassword();
        String bearer = bearerOf(login(USERNAME, temporaryPassword));

        changePassword(bearer, temporaryPassword, NEW_PASSWORD).andExpect(status().isNoContent());

        assertThat(jdbcTemplate.queryForObject("select temporary_password_expires_at from person where id = ?",
                java.time.LocalDateTime.class, personId)).isNull();
    }

    @Test
    void existingAccountsAreNotForcedToChangeTheirPassword() {
        assertThat(mustChangePasswordInDatabase()).isFalse();
    }

    private String issueAndCapturePassword() {
        temporaryCredentialsIssuer.issueTemporaryCredentials(personId);
        ArgumentCaptor<String> password = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendTemporaryCredentials(any(MailRecipient.class), anyString(), anyString(), password.capture(), anyLong());
        return password.getValue();
    }

    private boolean mustChangePasswordInDatabase() {
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject("select must_change_password from person where id = ?", Boolean.class, personId));
    }

    private MvcResult login(String username, String password) throws Exception {
        return mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}")).andReturn();
    }

    private String bearerOf(MvcResult login) throws Exception {
        return "Bearer " + JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken");
    }

    private org.springframework.test.web.servlet.ResultActions changePassword(String bearer, String current, String next) throws Exception {
        return mockMvc.perform(put("/me/password").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"" + current + "\",\"newPassword\":\"" + next + "\"}"));
    }
}

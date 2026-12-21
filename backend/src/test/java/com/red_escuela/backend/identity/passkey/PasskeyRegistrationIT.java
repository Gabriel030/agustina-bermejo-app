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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.passkey.enabled=true",
        "app.passkey.rp-id=plataforma.example.edu.ar",
        "app.passkey.allowed-origins=https://plataforma.example.edu.ar",
        "app.passkey.max-per-person=2",
        "auth.rate-limit.passkey.capacity=1000"
})
class PasskeyRegistrationIT extends AbstractIntegrationTest {

    private static final String RP_ID = "plataforma.example.edu.ar";
    private static final String ORIGIN = "https://" + RP_ID;
    private static final String USERNAME = "passkey.registration.user";
    private static final String OTHER_USERNAME = "passkey.registration.other";
    private static final String PASSWORD = "Correcta123";
    private static final String USER_AGENT = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36";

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

    @BeforeEach
    void createPeople() {
        cleanUp();
        personId = createPerson(USERNAME, "79990101", PASSWORD);
        otherPersonId = createPerson(OTHER_USERNAME, "79990102", PASSWORD);
    }

    @AfterEach
    void cleanUp() {
        for (String username : List.of(USERNAME, OTHER_USERNAME)) {
            String ids = "(select id from person where username = ?)";
            jdbcTemplate.update("delete from passkey_challenge where person_id in " + ids, username);
            jdbcTemplate.update("delete from person_passkey where person_id in " + ids, username);
            jdbcTemplate.update("delete from person_passkey_handle where person_id in " + ids, username);
            jdbcTemplate.update("delete from person_mfa_recovery_code where person_id in " + ids, username);
            jdbcTemplate.update("delete from person_mfa where person_id in " + ids, username);
            jdbcTemplate.update("delete from refresh_token where person_id in " + ids, username);
            jdbcTemplate.update("delete from login_attempt where attempted_username = ?", username);
            jdbcTemplate.update("delete from audit_log where entity_type = 'PERSON' and action like 'PASSKEY_%' and entity_id in " + ids, username);
            jdbcTemplate.update("delete from person where username = ?", username);
        }
    }

    @Test
    void registrationStoresCredentialWithCurrentRpId() throws Exception {
        String bearer = signIn(USERNAME);
        SoftwareAuthenticator authenticator = SoftwareAuthenticator.withRandomCredentialId();

        StartedRegistration options = startRegistration(bearer, PASSWORD);
        MvcResult created = verify(bearer, options, authenticator, ORIGIN, RP_ID, true, "Celular de Lucía")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deviceName").value("Celular de Lucía"))
                .andExpect(jsonPath("$.deviceKind").value("PHONE"))
                .andExpect(jsonPath("$.lastUsedAt").doesNotExist())
                .andExpect(jsonPath("$.suspect").value(false))
                .andReturn();

        Map<String, Object> stored = jdbcTemplate.queryForMap(
                "select rp_id, sign_count, transports, user_agent_summary, revoked_at, credential_id, public_key_cose from person_passkey where person_id = ?", personId);
        assertThat(stored.get("rp_id")).isEqualTo(RP_ID);
        assertThat(stored.get("sign_count")).isEqualTo(0L);
        assertThat(stored.get("transports")).isEqualTo("internal");
        assertThat(stored.get("user_agent_summary")).isEqualTo("Chrome · Android");
        assertThat(stored.get("revoked_at")).isNull();
        assertThat((byte[]) stored.get("credential_id")).isEqualTo(authenticator.credentialId());
        assertThat((byte[]) stored.get("public_key_cose")).isNotEmpty();
        assertThat(JsonPath.<Integer>read(created.getResponse().getContentAsString(), "$.id")).isNotNull();
        assertThat(jdbcTemplate.queryForObject("select count(*) from audit_log where action = 'PASSKEY_REGISTERED' and entity_id = ?",
                Integer.class, personId)).isEqualTo(1);
        mockMvc.perform(get("/me/passkeys").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].deviceName").value("Celular de Lucía"))
                .andExpect(jsonPath("$.requireMfaCode").value(false))
                .andExpect(jsonPath("$.mfaEnabled").value(false))
                .andExpect(jsonPath("$.mfaRequiredByRole").value(false));
    }

    @Test
    void registrationOptionsAskForDiscoverableCredentialsWithUserVerification() throws Exception {
        String bearer = signIn(USERNAME);

        StartedRegistration options = startRegistration(bearer, PASSWORD);

        Map<String, Object> publicKey = options.publicKey();
        assertThat(publicKey.get("attestation")).isEqualTo("none");
        assertThat(((Map<?, ?>) publicKey.get("rp")).get("id")).isEqualTo(RP_ID);
        Map<?, ?> selection = (Map<?, ?>) publicKey.get("authenticatorSelection");
        assertThat(selection.get("residentKey")).isEqualTo("required");
        assertThat(selection.get("userVerification")).isEqualTo("required");
        Map<?, ?> user = (Map<?, ?>) publicKey.get("user");
        assertThat(user.get("name")).isEqualTo(USERNAME);
        String handle = jdbcTemplate.queryForObject("select encode(user_handle, 'base64') from person_passkey_handle where person_id = ?", String.class, personId);
        assertThat(java.util.Base64.getUrlDecoder().decode((String) user.get("id")))
                .isEqualTo(java.util.Base64.getMimeDecoder().decode(handle));
        assertThat(java.util.Base64.getUrlDecoder().decode((String) publicKey.get("challenge"))).hasSize(32);
        assertThat(startRegistration(bearer, PASSWORD).publicKey().get("challenge")).isNotEqualTo(publicKey.get("challenge"));
    }

    @Test
    void secondRegistrationExcludesTheCredentialsAlreadyRegistered() throws Exception {
        String bearer = signIn(USERNAME);
        SoftwareAuthenticator authenticator = SoftwareAuthenticator.withRandomCredentialId();
        register(bearer, authenticator, "Primero");

        StartedRegistration options = startRegistration(bearer, PASSWORD);

        List<?> excluded = (List<?>) options.publicKey().get("excludeCredentials");
        assertThat(excluded).hasSize(1);
        assertThat(java.util.Base64.getUrlDecoder().decode((String) ((Map<?, ?>) excluded.get(0)).get("id")))
                .isEqualTo(authenticator.credentialId());
    }

    @Test
    void registrationRejectsOriginOutsideAllowedList() throws Exception {
        String bearer = signIn(USERNAME);
        StartedRegistration options = startRegistration(bearer, PASSWORD);

        verify(bearer, options, SoftwareAuthenticator.withRandomCredentialId(), "https://evil.example.com", RP_ID, true, "Celular")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY_CHALLENGE"));

        assertThat(passkeyCount(personId)).isZero();
    }

    @Test
    void registrationRejectsWrongRpIdHash() throws Exception {
        String bearer = signIn(USERNAME);
        StartedRegistration options = startRegistration(bearer, PASSWORD);

        verify(bearer, options, SoftwareAuthenticator.withRandomCredentialId(), ORIGIN, "otro.example.edu.ar", true, "Celular")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY_CHALLENGE"));

        assertThat(passkeyCount(personId)).isZero();
    }

    @Test
    void registrationRejectsMissingUserVerification() throws Exception {
        String bearer = signIn(USERNAME);
        StartedRegistration options = startRegistration(bearer, PASSWORD);

        verify(bearer, options, SoftwareAuthenticator.withRandomCredentialId(), ORIGIN, RP_ID, false, "Celular")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY_CHALLENGE"));

        assertThat(passkeyCount(personId)).isZero();
    }

    @Test
    void failedVerificationSpendsTheChallenge() throws Exception {
        String bearer = signIn(USERNAME);
        StartedRegistration options = startRegistration(bearer, PASSWORD);
        SoftwareAuthenticator authenticator = SoftwareAuthenticator.withRandomCredentialId();
        verify(bearer, options, authenticator, "https://evil.example.com", RP_ID, true, "Celular").andExpect(status().isBadRequest());

        verify(bearer, options, authenticator, ORIGIN, RP_ID, true, "Celular")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY_CHALLENGE"));

        assertThat(passkeyCount(personId)).isZero();
    }

    @Test
    void challengeCannotBeReused() throws Exception {
        String bearer = signIn(USERNAME);
        StartedRegistration options = startRegistration(bearer, PASSWORD);
        verify(bearer, options, SoftwareAuthenticator.withRandomCredentialId(), ORIGIN, RP_ID, true, "Primero").andExpect(status().isCreated());

        verify(bearer, options, SoftwareAuthenticator.withRandomCredentialId(), ORIGIN, RP_ID, true, "Segundo")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY_CHALLENGE"));

        assertThat(passkeyCount(personId)).isEqualTo(1);
    }

    @Test
    void expiredChallengeIsRejected() throws Exception {
        String bearer = signIn(USERNAME);
        StartedRegistration options = startRegistration(bearer, PASSWORD);
        jdbcTemplate.update("update passkey_challenge set expires_at = ? where person_id = ?", LocalDateTime.now().minusMinutes(5), personId);

        verify(bearer, options, SoftwareAuthenticator.withRandomCredentialId(), ORIGIN, RP_ID, true, "Celular")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY_CHALLENGE"));
    }

    @Test
    void challengeOfAnotherPersonIsRejected() throws Exception {
        String bearer = signIn(USERNAME);
        String otherBearer = signIn(OTHER_USERNAME);
        StartedRegistration options = startRegistration(otherBearer, PASSWORD);

        verify(bearer, options, SoftwareAuthenticator.withRandomCredentialId(), ORIGIN, RP_ID, true, "Celular")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PASSKEY_CHALLENGE"));

        assertThat(passkeyCount(personId)).isZero();
        assertThat(passkeyCount(otherPersonId)).isZero();
    }

    @Test
    void registrationRequiresCurrentPassword() throws Exception {
        String bearer = signIn(USERNAME);

        mockMvc.perform(optionsRequest(bearer, "Incorrecta1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CURRENT_PASSWORD"));
        mockMvc.perform(post("/me/passkeys/registration/options").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CURRENT_PASSWORD"));

        assertThat(jdbcTemplate.queryForObject("select count(*) from passkey_challenge where person_id = ?", Integer.class, personId)).isZero();
    }

    @Test
    void registrationSkipsPasswordWhenThePersonHasNone() throws Exception {
        String bearer = signIn(USERNAME);
        jdbcTemplate.update("update person set password = null where id = ?", personId);

        mockMvc.perform(post("/me/passkeys/registration/options").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.challengeId").isNotEmpty());
    }

    @Test
    void registrationBlockedWhilePasswordChangeRequired() throws Exception {
        jdbcTemplate.update("update person set must_change_password = true, temporary_password_expires_at = ? where id = ?",
                LocalDateTime.now().plusDays(1), personId);
        String bearer = signIn(USERNAME);

        mockMvc.perform(optionsRequest(bearer, PASSWORD))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
        mockMvc.perform(get("/me/passkeys").header("Authorization", bearer))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
        mockMvc.perform(put("/me/passkeys/settings").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"requireMfaCode\":false,\"currentPassword\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void registrationRejectsDuplicateCredential() throws Exception {
        String bearer = signIn(USERNAME);
        SoftwareAuthenticator authenticator = SoftwareAuthenticator.withRandomCredentialId();
        register(bearer, authenticator, "Primero");
        StartedRegistration options = startRegistration(bearer, PASSWORD);

        verify(bearer, options, authenticator, ORIGIN, RP_ID, true, "Segundo")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PASSKEY_ALREADY_REGISTERED"));

        assertThat(passkeyCount(personId)).isEqualTo(1);
    }

    @Test
    void registrationRejectsDuplicateCredentialOfAnotherPerson() throws Exception {
        SoftwareAuthenticator authenticator = SoftwareAuthenticator.withRandomCredentialId();
        register(signIn(OTHER_USERNAME), authenticator, "Del otro");
        String bearer = signIn(USERNAME);
        StartedRegistration options = startRegistration(bearer, PASSWORD);

        verify(bearer, options, authenticator, ORIGIN, RP_ID, true, "Mio")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PASSKEY_ALREADY_REGISTERED"));
    }

    @Test
    void registrationRejectsBeyondLimit() throws Exception {
        String bearer = signIn(USERNAME);
        register(bearer, SoftwareAuthenticator.withRandomCredentialId(), "Uno");
        register(bearer, SoftwareAuthenticator.withRandomCredentialId(), "Dos");

        mockMvc.perform(optionsRequest(bearer, PASSWORD))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PASSKEY_LIMIT_REACHED"));
        StartedRegistration options = startRegistration(otherBearer(), PASSWORD);
        verify(otherBearer(), options, SoftwareAuthenticator.withRandomCredentialId(), ORIGIN, RP_ID, true, "Uno").andExpect(status().isCreated());
    }

    @Test
    void verifyRejectsBeyondLimitWithoutSpendingTheChallenge() throws Exception {
        String bearer = signIn(USERNAME);
        StartedRegistration options = startRegistration(bearer, PASSWORD);
        jdbcTemplate.update("insert into person_passkey (person_id, rp_id, credential_id, public_key_cose, device_name, created_at) values (?, ?, ?, ?, 'A', now()), (?, ?, ?, ?, 'B', now())",
                personId, RP_ID, new byte[]{1}, new byte[]{1}, personId, RP_ID, new byte[]{2}, new byte[]{1});

        verify(bearer, options, SoftwareAuthenticator.withRandomCredentialId(), ORIGIN, RP_ID, true, "C")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PASSKEY_LIMIT_REACHED"));

        assertThat(jdbcTemplate.queryForObject("select count(*) from passkey_challenge where person_id = ? and consumed_at is null", Integer.class, personId)).isEqualTo(1);
    }

    @Test
    void registrationRejectsRepeatedNameIgnoringCase() throws Exception {
        String bearer = signIn(USERNAME);
        register(bearer, SoftwareAuthenticator.withRandomCredentialId(), "Mi celular");
        StartedRegistration options = startRegistration(bearer, PASSWORD);

        verify(bearer, options, SoftwareAuthenticator.withRandomCredentialId(), ORIGIN, RP_ID, true, "  MI CELULAR ")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PASSKEY_NAME_TAKEN"));

        assertThat(passkeyCount(personId)).isEqualTo(1);
    }

    @Test
    void registrationRejectsNamesLongerThanSixtyCharacters() throws Exception {
        String bearer = signIn(USERNAME);
        StartedRegistration options = startRegistration(bearer, PASSWORD);

        verify(bearer, options, SoftwareAuthenticator.withRandomCredentialId(), ORIGIN, RP_ID, true, "x".repeat(61))
                .andExpect(status().isBadRequest());
        verify(bearer, options, SoftwareAuthenticator.withRandomCredentialId(), ORIGIN, RP_ID, true, "   ")
                .andExpect(status().isBadRequest());
    }

    @Test
    void renameChangesTheNameAndRejectsRepeatedOnes() throws Exception {
        String bearer = signIn(USERNAME);
        Long first = register(bearer, SoftwareAuthenticator.withRandomCredentialId(), "Uno");
        register(bearer, SoftwareAuthenticator.withRandomCredentialId(), "Dos");

        mockMvc.perform(patch("/me/passkeys/" + first).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"deviceName\":\"dos\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PASSKEY_NAME_TAKEN"));
        mockMvc.perform(patch("/me/passkeys/" + first).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"deviceName\":\"UNO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deviceName").value("UNO"));

        assertThat(jdbcTemplate.queryForObject("select device_name from person_passkey where id = ?", String.class, first)).isEqualTo("UNO");
        assertThat(jdbcTemplate.queryForObject("select count(*) from audit_log where action = 'PASSKEY_RENAMED' and entity_id = ?", Integer.class, personId)).isEqualTo(1);
    }

    @Test
    void removeDeletesThePasskeyAndAuditsIt() throws Exception {
        String bearer = signIn(USERNAME);
        Long id = register(bearer, SoftwareAuthenticator.withRandomCredentialId(), "Uno");

        mockMvc.perform(delete("/me/passkeys/" + id).header("Authorization", bearer)).andExpect(status().isNoContent());

        assertThat(passkeyCount(personId)).isZero();
        assertThat(jdbcTemplate.queryForObject("select count(*) from audit_log where action = 'PASSKEY_REMOVED' and entity_id = ?", Integer.class, personId)).isEqualTo(1);
        mockMvc.perform(delete("/me/passkeys/" + id).header("Authorization", bearer)).andExpect(status().isNotFound());
    }

    @Test
    void removePasskeyOfAnotherPersonReturns404() throws Exception {
        Long foreign = register(signIn(OTHER_USERNAME), SoftwareAuthenticator.withRandomCredentialId(), "Ajeno");
        String bearer = signIn(USERNAME);

        mockMvc.perform(delete("/me/passkeys/" + foreign).header("Authorization", bearer))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PASSKEY_NOT_FOUND"));
        mockMvc.perform(patch("/me/passkeys/" + foreign).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"deviceName\":\"Robado\"}"))
                .andExpect(status().isNotFound());

        assertThat(passkeyCount(otherPersonId)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("select device_name from person_passkey where id = ?", String.class, foreign)).isEqualTo("Ajeno");
    }

    @Test
    void listOmitsCredentialsOfAnotherRpIdAndRevokedOnes() throws Exception {
        String bearer = signIn(USERNAME);
        register(bearer, SoftwareAuthenticator.withRandomCredentialId(), "Vigente");
        jdbcTemplate.update("insert into person_passkey (person_id, rp_id, credential_id, public_key_cose, device_name, created_at) values (?, 'viejo.example.edu.ar', ?, ?, 'Viejo', now())",
                personId, new byte[]{7}, new byte[]{1});
        jdbcTemplate.update("insert into person_passkey (person_id, rp_id, credential_id, public_key_cose, device_name, created_at, revoked_at) values (?, ?, ?, ?, 'Revocado', now(), now())",
                personId, RP_ID, new byte[]{8}, new byte[]{1});

        mockMvc.perform(get("/me/passkeys").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].deviceName").value("Vigente"));
    }

    @Test
    void optionRequiresTotpEnabled() throws Exception {
        String bearer = signIn(USERNAME);

        mockMvc.perform(settingsRequest(bearer, true, null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MFA_NOT_ENABLED"));

        enableTotp(bearer);

        mockMvc.perform(settingsRequest(bearer, true, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requireMfaCode").value(true));
        mockMvc.perform(get("/me/passkeys").header("Authorization", bearer))
                .andExpect(jsonPath("$.requireMfaCode").value(true))
                .andExpect(jsonPath("$.mfaEnabled").value(true));
    }

    @Test
    void turningOptionOffRequiresCurrentPassword() throws Exception {
        String bearer = signIn(USERNAME);
        enableTotp(bearer);
        mockMvc.perform(settingsRequest(bearer, true, null)).andExpect(status().isOk());

        mockMvc.perform(settingsRequest(bearer, false, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CURRENT_PASSWORD"));
        mockMvc.perform(settingsRequest(bearer, false, "Incorrecta1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CURRENT_PASSWORD"));
        assertThat(requireMfaCodeOf(personId)).isTrue();

        mockMvc.perform(settingsRequest(bearer, false, PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requireMfaCode").value(false));
        assertThat(requireMfaCodeOf(personId)).isFalse();
    }

    @Test
    void disablingTotpTurnsOffRequireCodeOption() throws Exception {
        String bearer = signIn(USERNAME);
        String secret = enableTotp(bearer);
        mockMvc.perform(settingsRequest(bearer, true, null)).andExpect(status().isOk());
        assertThat(requireMfaCodeOf(personId)).isTrue();

        mockMvc.perform(post("/me/mfa/disable").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"" + PASSWORD + "\",\"code\":\"" + codeFor(secret, 1) + "\"}"))
                .andExpect(status().isNoContent());

        assertThat(requireMfaCodeOf(personId)).isFalse();
        mockMvc.perform(get("/me/passkeys").header("Authorization", bearer))
                .andExpect(jsonPath("$.requireMfaCode").value(false))
                .andExpect(jsonPath("$.mfaEnabled").value(false));
    }

    @Test
    void passkeyDoesNotDisableExistingTotp() throws Exception {
        String bearer = signIn(USERNAME);
        enableTotp(bearer);

        register(bearer, SoftwareAuthenticator.withRandomCredentialId(), "Celular");

        assertThat(jdbcTemplate.queryForObject("select count(*) from person_mfa where person_id = ? and confirmed_at is not null", Integer.class, personId)).isEqualTo(1);
    }

    @Test
    void unauthenticatedRequestsAreRejected() throws Exception {
        mockMvc.perform(get("/me/passkeys")).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/me/passkeys/1")).andExpect(status().isUnauthorized());
    }

    private String otherBearer() throws Exception {
        return signIn(OTHER_USERNAME);
    }

    private Long register(String bearer, SoftwareAuthenticator authenticator, String deviceName) throws Exception {
        StartedRegistration options = startRegistration(bearer, PASSWORD);
        MvcResult result = verify(bearer, options, authenticator, ORIGIN, RP_ID, true, deviceName)
                .andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private StartedRegistration startRegistration(String bearer, String password) throws Exception {
        MvcResult result = mockMvc.perform(optionsRequest(bearer, password)).andExpect(status().isOk()).andReturn();
        String body = result.getResponse().getContentAsString();
        return new StartedRegistration(JsonPath.read(body, "$.challengeId"), JsonPath.read(body, "$.publicKey"));
    }

    private record StartedRegistration(String challengeId, Map<String, Object> publicKey) {
    }

    private MockHttpServletRequestBuilder optionsRequest(String bearer, String password) {
        return post("/me/passkeys/registration/options").header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content("{\"currentPassword\":\"" + password + "\"}");
    }

    private org.springframework.test.web.servlet.ResultActions verify(String bearer, StartedRegistration options,
                                                                      SoftwareAuthenticator authenticator, String origin,
                                                                      String rpIdForHash, boolean userVerified,
                                                                      String deviceName) throws Exception {
        Map<String, Object> body = Map.of(
                "challengeId", options.challengeId(),
                "credential", authenticator.register(options.publicKey(), origin, rpIdForHash, userVerified, List.of("internal")),
                "deviceName", deviceName);
        return mockMvc.perform(post("/me/passkeys/registration/verify").header("Authorization", bearer)
                .header("User-Agent", USER_AGENT)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)));
    }

    private MockHttpServletRequestBuilder settingsRequest(String bearer, boolean requireMfaCode, String currentPassword) {
        String password = currentPassword == null ? "" : ",\"currentPassword\":\"" + currentPassword + "\"";
        return put("/me/passkeys/settings").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                .content("{\"requireMfaCode\":" + requireMfaCode + password + "}");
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

    private boolean requireMfaCodeOf(Long id) {
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject("select require_mfa_code from person_passkey_handle where person_id = ?", Boolean.class, id));
    }

    private int passkeyCount(Long id) {
        return jdbcTemplate.queryForObject("select count(*) from person_passkey where person_id = ?", Integer.class, id);
    }

    private String signIn(String username) throws Exception {
        MvcResult login = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}")).andReturn();
        assertThat(login.getResponse().getStatus()).isEqualTo(200);
        return "Bearer " + JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken");
    }

    private Long createPerson(String username, String dni, String password) {
        return new TransactionTemplate(transactionManager).execute(status -> {
            Address address = new Address();
            entityManager.persist(address);
            Person person = new Person();
            person.setName("Persona");
            person.setLastname("Huella");
            person.setUsername(username);
            person.setDni(dni);
            person.setEmail(username + "@example.com");
            person.setPassword(passwordEncoder.encode(password));
            person.setAuthProvider(AuthProvider.LOCAL);
            person.setAddress(address);
            person.setStatus(StatusType.ACTIVE);
            entityManager.persist(person);
            return person.getId();
        });
    }
}

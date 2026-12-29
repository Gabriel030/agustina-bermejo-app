package com.red_escuela.backend.identity.controller;

import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.specialist.PasskeyCredentialLookup;
import com.red_escuela.backend.identity.specialist.PasskeyRelyingParty;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.yubico.webauthn.RegisteredCredential;
import com.yubico.webauthn.data.ByteArray;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class PasskeyAvailabilityEnabledIT extends AbstractIntegrationTest {

    private static final byte[] USER_HANDLE = {1, 2, 3, 4};
    private static final byte[] CREDENTIAL_ID = {9, 8, 7};

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasskeyRelyingParty passkeyRelyingParty;

    @Autowired
    private PasskeyCredentialLookup passkeyCredentialLookup;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private Long personId;

    @BeforeEach
    void createPersonWithHandle() {
        personId = transactionTemplate.execute(status -> {
            String dni = "7" + System.nanoTime();
            Address address = new Address();
            entityManager.persist(address);
            Person person = new Person();
            person.setName("Persona");
            person.setLastname(dni);
            person.setDni(dni);
            person.setUsername(dni);
            person.setEmail(dni + "@example.com");
            person.setEmailVerified(true);
            person.setAddress(address);
            person.setStatus(StatusType.ACTIVE);
            entityManager.persist(person);
            return person.getId();
        });
        jdbcTemplate.update("insert into person_passkey_handle (person_id, user_handle, created_at) values (?, ?, ?)",
                personId, USER_HANDLE, LocalDateTime.now());
    }

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("delete from person_passkey");
        jdbcTemplate.update("delete from person_passkey_handle");
    }

    private void insertPasskey(String rpId, boolean revoked) {
        jdbcTemplate.update("insert into person_passkey (person_id, rp_id, credential_id, public_key_cose, device_name, created_at, revoked_at) "
                + "values (?, ?, ?, ?, 'Celular', ?, ?)", personId, rpId, CREDENTIAL_ID, new byte[]{5, 5}, LocalDateTime.now(),
                revoked ? LocalDateTime.now() : null);
    }

    @Test
    void availabilityReportsTrueWhenPasskeysAreEnabled() throws Exception {
        mockMvc.perform(get("/auth/passkey/availability"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void relyingPartyIsBuiltFromTheConfiguration() {
        assertThat(passkeyRelyingParty.get().getIdentity().getId()).isEqualTo("plataforma.example.edu.ar");
        assertThat(passkeyRelyingParty.get().getOrigins()).containsExactly("https://plataforma.example.edu.ar");
    }

    @Test
    void credentialOfCurrentRpIdIsFoundForItsOwner() {
        insertPasskey("plataforma.example.edu.ar", false);

        assertThat(passkeyCredentialLookup.lookup(new ByteArray(CREDENTIAL_ID), new ByteArray(USER_HANDLE)))
                .map(RegisteredCredential::getSignatureCount).contains(0L);
        assertThat(passkeyCredentialLookup.getUsernameForUserHandle(new ByteArray(USER_HANDLE))).contains(String.valueOf(personId));
        assertThat(passkeyCredentialLookup.getCredentialIdsForUsername(String.valueOf(personId))).hasSize(1);
    }

    @Test
    void credentialsFromAnotherRpIdAreNotOffered() {
        insertPasskey("viejo.example.edu.ar", false);

        assertThat(passkeyCredentialLookup.lookup(new ByteArray(CREDENTIAL_ID), new ByteArray(USER_HANDLE))).isEmpty();
        assertThat(passkeyCredentialLookup.lookupAll(new ByteArray(CREDENTIAL_ID))).isEmpty();
        assertThat(passkeyCredentialLookup.getCredentialIdsForUsername(String.valueOf(personId))).isEmpty();
    }

    @Test
    void revokedCredentialIsNotFound() {
        insertPasskey("plataforma.example.edu.ar", true);

        assertThat(passkeyCredentialLookup.lookup(new ByteArray(CREDENTIAL_ID), new ByteArray(USER_HANDLE))).isEmpty();
        assertThat(passkeyCredentialLookup.getCredentialIdsForUsername(String.valueOf(personId))).isEmpty();
    }

    @Test
    void credentialIsNotFoundWithTheUserHandleOfAnotherPerson() {
        insertPasskey("plataforma.example.edu.ar", false);

        assertThat(passkeyCredentialLookup.lookup(new ByteArray(CREDENTIAL_ID), new ByteArray(new byte[]{6, 6, 6}))).isEmpty();
    }
}

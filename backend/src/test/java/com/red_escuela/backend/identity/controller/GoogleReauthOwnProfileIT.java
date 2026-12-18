package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.InvalidGoogleTokenException;
import com.red_escuela.backend.identity.infrastructure.GoogleIdTokenService;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.EmailVerificationTokenRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.ApplicationTime;
import com.red_escuela.backend.testsupport.SharedMockBeans;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@SharedMockBeans
@Transactional
class GoogleReauthOwnProfileIT extends AbstractIntegrationTest {

    private static final String SUBJECT = "google-subject-reauth";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private PersonRepository personRepository;
    @Autowired
    private EmailVerificationTokenRepository emailVerificationTokenRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private GoogleIdTokenService googleIdTokenService;

    private Person persistPerson(String username, String dni, boolean google) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Nombre");
        person.setLastname("Apellido");
        person.setUsername(username);
        person.setDni(dni);
        person.setEmail(username + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        if (google) {
            person.setAuthProvider(AuthProvider.GOOGLE);
            person.setGoogleSubjectId(SUBJECT);
        } else {
            person.setPassword(passwordEncoder.encode("Correcta123"));
        }
        Role role = roleRepository.findByName("ALUMNO").orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }

    private void putMe(Person person, String body, int expectedStatus, String expectedCode) throws Exception {
        var result = mockMvc.perform(put("/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + jwtService.generateAccessToken(person))
                        .content(body))
                .andExpect(status().is(expectedStatus));
        if (expectedCode != null) {
            result.andExpect(jsonPath("$.code").value(expectedCode));
        }
    }

    private void googleTokenIsValidFor(String idToken, String subject) {
        googleTokenIssuedAt(idToken, subject, ApplicationTime.instant());
    }

    private void googleTokenIssuedAt(String idToken, String subject, Instant issuedAt) {
        doReturn(new GoogleIdTokenService.GoogleProfile(subject, "g@example.com", "Ana", "Perez", issuedAt))
                .when(googleIdTokenService).verify(idToken);
    }

    private Person reload(Person person) {
        entityManager.flush();
        entityManager.clear();
        return personRepository.findById(person.getId()).orElseThrow();
    }

    @Test
    void googleAccountWithoutPasswordChangesItsEmailReauthenticatingWithGoogle() throws Exception {
        Person person = persistPerson("googleemail", "61000001", true);
        googleTokenIsValidFor("valid-token", SUBJECT);

        putMe(person, "{\"email\":\"nuevo.google@example.com\",\"googleIdToken\":\"valid-token\"}", 200, null);

        Person reloaded = reload(person);
        assertThat(reloaded.emailValue()).isEqualTo("googleemail@example.com");
        assertThat(emailVerificationTokenRepository
                .existsByPersonAndNewEmailIsNotNullAndExpiresAtAfter(reloaded, ApplicationTime.now())).isTrue();
    }

    @Test
    void googleAccountWithoutPasswordChangesItsDniReauthenticatingWithGoogle() throws Exception {
        Person person = persistPerson("googledni", "61000002", true);
        googleTokenIsValidFor("valid-token", SUBJECT);

        putMe(person, "{\"dni\":\"61000099\",\"googleIdToken\":\"valid-token\"}", 200, null);

        assertThat(reload(person).getDni()).isEqualTo("61000099");
    }

    @Test
    void googleAccountWithoutTokenCannotChangeItsEmailOrDni() throws Exception {
        Person person = persistPerson("googlenotoken", "61000003", true);

        putMe(person, "{\"email\":\"otro@example.com\",\"dni\":\"61000098\"}", 400, "GOOGLE_REAUTHENTICATION_FAILED");

        Person reloaded = reload(person);
        assertThat(reloaded.emailValue()).isEqualTo("googlenotoken@example.com");
        assertThat(reloaded.getDni()).isEqualTo("61000003");
    }

    @Test
    void googleAccountWithATokenOfAnotherGoogleAccountCannotChangeItsDni() throws Exception {
        Person person = persistPerson("googleother", "61000004", true);
        googleTokenIsValidFor("foreign-token", "someone-else");

        putMe(person, "{\"dni\":\"61000097\",\"googleIdToken\":\"foreign-token\"}", 400, "GOOGLE_REAUTHENTICATION_FAILED");

        assertThat(reload(person).getDni()).isEqualTo("61000004");
    }

    @Test
    void googleAccountWithATokenOlderThanFiveMinutesCannotChangeItsEmail() throws Exception {
        Person person = persistPerson("googlestale", "61000010", true);
        googleTokenIssuedAt("stale-token", person.getGoogleSubjectId(), ApplicationTime.instant().minus(Duration.ofMinutes(6)));

        putMe(person, "{\"email\":\"otro3@example.com\",\"googleIdToken\":\"stale-token\"}", 400, "GOOGLE_REAUTHENTICATION_EXPIRED");

        assertThat(emailVerificationTokenRepository
                .existsByPersonAndNewEmailIsNotNullAndExpiresAtAfter(reload(person), ApplicationTime.now())).isFalse();
    }

    @Test
    void googleAccountWithATokenWithoutIssuedAtCannotChangeItsDni() throws Exception {
        Person person = persistPerson("googlenoiat", "61000011", true);
        googleTokenIssuedAt("noiat-token", person.getGoogleSubjectId(), null);

        putMe(person, "{\"dni\":\"61000098\",\"googleIdToken\":\"noiat-token\"}", 400, "GOOGLE_REAUTHENTICATION_EXPIRED");
    }

    @Test
    void googleAccountWithAnInvalidTokenCannotChangeItsEmail() throws Exception {
        Person person = persistPerson("googleinvalid", "61000005", true);
        doThrow(new InvalidGoogleTokenException()).when(googleIdTokenService).verify("expired-token");

        putMe(person, "{\"email\":\"otro2@example.com\",\"googleIdToken\":\"expired-token\"}", 400, "GOOGLE_REAUTHENTICATION_FAILED");

        assertThat(emailVerificationTokenRepository
                .existsByPersonAndNewEmailIsNotNullAndExpiresAtAfter(reload(person), ApplicationTime.now())).isFalse();
    }

    @Test
    void passwordAccountKeepsReauthenticatingWithItsPasswordAndIgnoresAGoogleToken() throws Exception {
        Person person = persistPerson("passwordowner", "61000006", false);
        googleTokenIsValidFor("valid-token", SUBJECT);

        putMe(person, "{\"dni\":\"61000096\",\"googleIdToken\":\"valid-token\"}", 400, "INVALID_CURRENT_PASSWORD");
        putMe(person, "{\"dni\":\"61000096\",\"currentPassword\":\"Correcta123\"}", 200, null);

        assertThat(reload(person).getDni()).isEqualTo("61000096");
    }

    @Test
    void profileTellsWhichAccountsReauthenticateWithGoogle() throws Exception {
        Person google = persistPerson("profilegoogle", "61000007", true);
        Person password = persistPerson("profilepassword", "61000008", false);

        mockMvc.perform(get("/me").header("Authorization", "Bearer " + jwtService.generateAccessToken(google)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reauthenticatesWithGoogle").value(true));
        mockMvc.perform(get("/me").header("Authorization", "Bearer " + jwtService.generateAccessToken(password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reauthenticatesWithGoogle").value(false));
    }
}

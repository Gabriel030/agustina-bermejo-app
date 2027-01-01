package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.exception.PersonAlreadyActivatedException;
import com.red_escuela.backend.identity.exception.PersonNotEligibleForActivationException;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.mail.EmailService;
import com.red_escuela.backend.shared.time.ApplicationTime;
import com.red_escuela.backend.testsupport.SharedMockBeans;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
@SharedMockBeans
class StudentTemporaryCredentialsIssuerIT extends AbstractIntegrationTest {

    private static final String USERNAME = "student.temporary.credentials";
    private static final Duration WEEK = Duration.ofDays(7);

    @Autowired
    private TemporaryCredentialsIssuer issuer;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private EmailService emailService;

    private Long personId;

    @BeforeEach
    void createStudentWithoutPassword() {
        cleanUp();
        personId = new TransactionTemplate(transactionManager).execute(status -> {
            Address address = new Address();
            entityManager.persist(address);
            Person person = new Person();
            person.setName("Alumna");
            person.setLastname("Temporal");
            person.setUsername(USERNAME);
            person.setDni("79990088");
            person.setEmail(USERNAME + "@example.com");
            person.setAuthProvider(AuthProvider.LOCAL);
            person.setAddress(address);
            person.setStatus(StatusType.ACTIVE);
            person.getRoles().add(roleRepository.findByName("ALUMNO").orElseThrow());
            entityManager.persist(person);
            return person.getId();
        });
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from refresh_token where person_id in (select id from person where username = ?)", USERNAME);
        jdbc.update("delete from audit_log where action = 'TEMPORARY_CREDENTIALS_ISSUED' and entity_id in (select id from person where username = ?)", USERNAME);
        jdbc.update("delete from person_role where person_id in (select id from person where username = ?)", USERNAME);
        jdbc.update("delete from person where username = ?", USERNAME);
    }

    private String passwordHash() {
        return jdbc.queryForObject("select password from person where id = ?", String.class, personId);
    }

    @Test
    void anEligibleStudentGetsATemporaryPasswordWithTheGivenValidityAndNoMailIsSentByIdentity() {
        IssuedStudentTemporaryCredentials credentials = issuer.issueStudentTemporaryCredentials(personId, WEEK);

        assertThat(credentials.temporaryPassword()).hasSize(14);
        assertThat(credentials.email()).isEqualTo(USERNAME + "@example.com");
        assertThat(credentials.toString()).doesNotContain(credentials.temporaryPassword());
        assertThat(jdbc.queryForObject("select must_change_password from person where id = ?", Boolean.class, personId)).isTrue();
        assertThat(jdbc.queryForObject("select temporary_password_expires_at from person where id = ?", LocalDateTime.class, personId))
                .isCloseTo(ApplicationTime.now().plus(WEEK), within(1, ChronoUnit.MINUTES));
        verify(emailService, never()).sendTemporaryCredentials(any(), anyString(), anyString(), anyString(), anyLong());
    }

    @Test
    void aStudentWhoAlreadyChoseAPasswordIsRejectedAndKeepsIt() {
        jdbc.update("update person set password = 'chosen-hash', must_change_password = false where id = ?", personId);

        assertThatThrownBy(() -> issuer.issueStudentTemporaryCredentials(personId, WEEK)).isInstanceOf(PersonAlreadyActivatedException.class);

        assertThat(passwordHash()).isEqualTo("chosen-hash");
    }

    @Test
    void aStudentWithAPendingTemporaryPasswordGetsANewOne() {
        IssuedStudentTemporaryCredentials first = issuer.issueStudentTemporaryCredentials(personId, WEEK);
        String firstHash = passwordHash();

        IssuedStudentTemporaryCredentials second = issuer.issueStudentTemporaryCredentials(personId, Duration.ofDays(2));

        assertThat(second.temporaryPassword()).isNotEqualTo(first.temporaryPassword());
        assertThat(passwordHash()).isNotEqualTo(firstHash);
        assertThat(second.expiresAt()).isBefore(first.expiresAt());
    }

    @Test
    void anInactiveStudentIsNotEligibleAndGetsNoPassword() {
        jdbc.update("update person set status = 'INACTIVE' where id = ?", personId);

        assertThatThrownBy(() -> issuer.issueStudentTemporaryCredentials(personId, WEEK)).isInstanceOf(PersonNotEligibleForActivationException.class);

        assertThat(passwordHash()).isNull();
    }

    @Test
    void aPersonWithoutEmailIsNotEligibleAndGetsNoPassword() {
        jdbc.update("update person set email = null where id = ?", personId);

        assertThatThrownBy(() -> issuer.issueStudentTemporaryCredentials(personId, WEEK)).isInstanceOf(PersonNotEligibleForActivationException.class);

        assertThat(passwordHash()).isNull();
    }

    @Test
    void aPersonWithoutTheStudentRoleIsNotEligibleAndGetsNoPassword() {
        jdbc.update("delete from person_role where person_id = ?", personId);

        assertThatThrownBy(() -> issuer.issueStudentTemporaryCredentials(personId, WEEK)).isInstanceOf(PersonNotEligibleForActivationException.class);

        assertThat(passwordHash()).isNull();
    }
}

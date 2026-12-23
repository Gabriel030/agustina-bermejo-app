package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.RefreshToken;
import com.red_escuela.backend.identity.exception.PersonAlreadyActivatedException;
import com.red_escuela.backend.identity.exception.PersonNotEligibleForActivationException;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.exception.TemporaryCredentialsEmailMissingException;
import com.red_escuela.backend.identity.infrastructure.AccountAccessStateCache;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RefreshTokenRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class TemporaryCredentialsIssuer {
    private static final String STUDENT_ROLE = "ALUMNO";

    private final PersonRepository personRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AccountAccessStateCache accountAccessStateCache;
    private final PasswordEncoder passwordEncoder;
    private final TemporaryPasswordGenerator temporaryPasswordGenerator;
    private final TemporaryCredentialsMailer temporaryCredentialsMailer;
    private final AuditTrail auditTrail;
    private final long validityHours;

    public TemporaryCredentialsIssuer(PersonRepository personRepository, RefreshTokenRepository refreshTokenRepository,
                                      AccountAccessStateCache accountAccessStateCache, PasswordEncoder passwordEncoder,
                                      TemporaryPasswordGenerator temporaryPasswordGenerator,
                                      TemporaryCredentialsMailer temporaryCredentialsMailer, AuditTrail auditTrail,
                                      @Value("${auth.temporary-password.validity-hours}") long validityHours) {
        this.personRepository = personRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.accountAccessStateCache = accountAccessStateCache;
        this.passwordEncoder = passwordEncoder;
        this.temporaryPasswordGenerator = temporaryPasswordGenerator;
        this.temporaryCredentialsMailer = temporaryCredentialsMailer;
        this.auditTrail = auditTrail;
        this.validityHours = validityHours;
    }

    @Transactional
    public IssuedTemporaryCredentials issueTemporaryCredentials(Long personId) {
        Person person = personRepository.findByIdForUpdate(personId)
                .orElseThrow(() -> new PersonNotFoundException(personId));
        String email = person.emailValue();
        if (email == null || email.isBlank()) {
            throw new TemporaryCredentialsEmailMissingException(personId);
        }
        Duration validity = Duration.ofHours(validityHours);
        String temporaryPassword = rotateTemporaryPassword(person, validity);
        temporaryCredentialsMailer.sendAfterCommit(personId, person.getName(), email, temporaryPassword, validityHours);
        return new IssuedTemporaryCredentials(personId, email);
    }

    @Transactional
    public IssuedStudentTemporaryCredentials issueStudentTemporaryCredentials(Long personId, Duration validity) {
        Person person = personRepository.findByIdForUpdate(personId)
                .orElseThrow(() -> new PersonNotFoundException(personId));
        if (person.getPassword() != null && !person.isMustChangePassword()) {
            throw new PersonAlreadyActivatedException(personId);
        }
        if (!isEligibleStudent(person)) {
            throw new PersonNotEligibleForActivationException(personId);
        }
        String temporaryPassword = rotateTemporaryPassword(person, validity);
        return new IssuedStudentTemporaryCredentials(personId, person.getName(), person.emailValue(), temporaryPassword,
                person.getTemporaryPasswordExpiresAt());
    }

    private boolean isEligibleStudent(Person person) {
        boolean active = person.getStatus() == StatusType.ACTIVE;
        boolean hasEmail = person.emailValue() != null && !person.emailValue().isBlank();
        boolean isStudent = person.getRoles().stream().anyMatch(role -> STUDENT_ROLE.equals(role.getName()));
        return active && hasEmail && isStudent;
    }

    private String rotateTemporaryPassword(Person person, Duration validity) {
        String temporaryPassword = temporaryPasswordGenerator.generate();
        LocalDateTime expiresAt = ApplicationTime.now().plus(validity);
        person.setPassword(passwordEncoder.encode(temporaryPassword));
        person.setMustChangePassword(true);
        person.setTemporaryPasswordExpiresAt(expiresAt);
        person.setFailedLoginAttempts(0);
        person.setLockedUntil(null);
        personRepository.save(person);
        revokeSessions(person);
        auditTrail.record(new AuditRecord(AuditAction.TEMPORARY_CREDENTIALS_ISSUED, AuditEntityType.PERSON, person.getId(),
                null, null, null));
        return temporaryPassword;
    }

    private void revokeSessions(Person person) {
        List<RefreshToken> tokens = refreshTokenRepository.findByPerson(person);
        tokens.forEach(token -> {
            token.setRevoked(true);
            token.setGraceUsed(true);
        });
        refreshTokenRepository.saveAll(tokens);
        personRepository.incrementTokenVersion(person.getId());
        accountAccessStateCache.evictNowAndAfterCommit(person.getId());
    }
}

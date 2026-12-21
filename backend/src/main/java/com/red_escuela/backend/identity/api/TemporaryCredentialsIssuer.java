package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.RefreshToken;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.exception.TemporaryCredentialsEmailMissingException;
import com.red_escuela.backend.identity.infrastructure.AccountAccessStateCache;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RefreshTokenRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class TemporaryCredentialsIssuer {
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
        String temporaryPassword = temporaryPasswordGenerator.generate();
        person.setPassword(passwordEncoder.encode(temporaryPassword));
        person.setMustChangePassword(true);
        person.setTemporaryPasswordExpiresAt(ApplicationTime.now().plusHours(validityHours));
        person.setFailedLoginAttempts(0);
        person.setLockedUntil(null);
        personRepository.save(person);
        revokeSessions(person);
        auditTrail.record(new AuditRecord(AuditAction.TEMPORARY_CREDENTIALS_ISSUED, AuditEntityType.PERSON, personId,
                null, null, null));
        temporaryCredentialsMailer.sendAfterCommit(personId, person.getName(), email, temporaryPassword, validityHours);
        return new IssuedTemporaryCredentials(personId, email);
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

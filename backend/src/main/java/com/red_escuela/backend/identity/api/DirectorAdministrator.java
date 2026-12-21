package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.DirectorNotFoundException;
import com.red_escuela.backend.identity.exception.DniAlreadyExistsException;
import com.red_escuela.backend.identity.exception.EmailAlreadyExistsException;
import com.red_escuela.backend.identity.exception.LastActiveDirectorException;
import com.red_escuela.backend.identity.exception.RoleNotFoundException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.identity.entity.RefreshToken;
import com.red_escuela.backend.identity.infrastructure.AccountAccessStateCache;
import com.red_escuela.backend.identity.repository.RefreshTokenRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.domain.DocumentType;
import com.red_escuela.backend.shared.domain.EmailAddress;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class DirectorAdministrator {
    private static final String DIRECTOR_ROLE = "DIRECTOR";

    private final PersonRepository personRepository;
    private final RoleRepository roleRepository;
    private final BasePersonCreator basePersonCreator;
    private final TemporaryCredentialsIssuer temporaryCredentialsIssuer;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AccountAccessStateCache accountAccessStateCache;
    private final AuditTrail auditTrail;

    public DirectorAdministrator(PersonRepository personRepository, RoleRepository roleRepository, BasePersonCreator basePersonCreator,
                                 TemporaryCredentialsIssuer temporaryCredentialsIssuer, RefreshTokenRepository refreshTokenRepository,
                                 AccountAccessStateCache accountAccessStateCache, AuditTrail auditTrail) {
        this.personRepository = personRepository;
        this.roleRepository = roleRepository;
        this.basePersonCreator = basePersonCreator;
        this.temporaryCredentialsIssuer = temporaryCredentialsIssuer;
        this.refreshTokenRepository = refreshTokenRepository;
        this.accountAccessStateCache = accountAccessStateCache;
        this.auditTrail = auditTrail;
    }

    @Transactional(readOnly = true)
    public List<DirectorSummary> list() {
        return personRepository.findByRoles_NameOrderByLastnameAscNameAsc(DIRECTOR_ROLE).stream()
                .map(person -> new DirectorSummary(person.emailValue(), person.getName() + " " + person.getLastname(), person.getStatus() == StatusType.ACTIVE))
                .toList();
    }

    @Transactional
    public void create(String firstName, String lastName, String email, DocumentType documentType, String documentNumber) {
        var existing = personRepository.findByEmail(EmailAddress.of(email));
        if (existing.isPresent()) {
            if (isDirector(existing.get())) {
                return;
            }
            throw new EmailAlreadyExistsException(email);
        }
        Person person = basePersonCreator.createBasePerson(firstName, lastName, email);
        person.changeDocument(documentType, documentNumber);
        person.setUsername(person.getDni());
        Role role = roleRepository.findByName(DIRECTOR_ROLE).orElseThrow(() -> new RoleNotFoundException(DIRECTOR_ROLE));
        person.getRoles().add(role);
        try {
            personRepository.saveAndFlush(person);
        } catch (DataIntegrityViolationException e) {
            throw new DniAlreadyExistsException(person.getDocumentType(), person.getDni());
        }
        temporaryCredentialsIssuer.issueTemporaryCredentials(person.getId());
    }

    @Transactional
    public void resendAccess(String email) {
        Person person = findDirector(email);
        if (person.getStatus() != StatusType.ACTIVE) {
            throw new DirectorNotFoundException();
        }
        temporaryCredentialsIssuer.issueTemporaryCredentials(person.getId());
    }

    @Transactional
    public void deactivate(String email) {
        Person person = findDirector(email);
        if (person.getStatus() != StatusType.ACTIVE) {
            return;
        }
        if (personRepository.countByRoles_NameAndStatus(DIRECTOR_ROLE, StatusType.ACTIVE) <= 1) {
            throw new LastActiveDirectorException();
        }
        person.setStatus(StatusType.INACTIVE);
        personRepository.save(person);
        revokeSessions(person);
        auditTrail.record(new AuditRecord(AuditAction.STAFF_WITHDRAWN, AuditEntityType.PERSON, person.getId(), null, StatusType.INACTIVE.name(), null));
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

    private Person findDirector(String email) {
        return personRepository.findByEmail(EmailAddress.of(email)).filter(this::isDirector).orElseThrow(DirectorNotFoundException::new);
    }

    private boolean isDirector(Person person) {
        return person.getRoles().stream().anyMatch(role -> DIRECTOR_ROLE.equals(role.getName()));
    }
}

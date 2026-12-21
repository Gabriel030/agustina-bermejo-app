package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonPasskey;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.repository.PersonPasskeyRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.specialist.IdentityAuditRecorder;
import com.red_escuela.backend.identity.specialist.SessionRevoker;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PasskeysAdminRevocationTransaction {
    private final PersonRepository personRepository;
    private final PersonPasskeyRepository personPasskeyRepository;
    private final SessionRevoker sessionRevoker;
    private final IdentityAuditRecorder identityAuditRecorder;
    private final CurrentActorFinder currentActorFinder;

    public PasskeysAdminRevocationTransaction(PersonRepository personRepository, PersonPasskeyRepository personPasskeyRepository,
                                              SessionRevoker sessionRevoker, IdentityAuditRecorder identityAuditRecorder,
                                              CurrentActorFinder currentActorFinder) {
        this.personRepository = personRepository;
        this.personPasskeyRepository = personPasskeyRepository;
        this.sessionRevoker = sessionRevoker;
        this.identityAuditRecorder = identityAuditRecorder;
        this.currentActorFinder = currentActorFinder;
    }

    @Transactional
    public void revokeAll(Long personId, String reason) {
        List<PersonPasskey> passkeys = personPasskeyRepository.findByPersonIdAndRevokedAtIsNull(personId);
        if (passkeys.isEmpty()) {
            return;
        }
        Person person = personRepository.findById(personId).orElseThrow(() -> new PersonNotFoundException(personId));
        Long actorPersonId = currentActorFinder.currentPersonId();
        LocalDateTime revokedAt = ApplicationTime.now();
        passkeys.forEach(passkey -> {
            passkey.setRevokedAt(revokedAt);
            passkey.setRevokedByPersonId(actorPersonId);
            passkey.setRevokeReason(reason);
        });
        personPasskeyRepository.saveAll(passkeys);
        sessionRevoker.revokeAllSessions(person);
        identityAuditRecorder.recordPasskeysRevoked(personId, passkeys, reason);
    }
}

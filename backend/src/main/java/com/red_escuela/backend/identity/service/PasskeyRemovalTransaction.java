package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.entity.PersonPasskey;
import com.red_escuela.backend.identity.exception.PasskeyNotFoundException;
import com.red_escuela.backend.identity.repository.PersonPasskeyRepository;
import com.red_escuela.backend.identity.specialist.IdentityAuditRecorder;
import com.red_escuela.backend.identity.specialist.PasskeySettings;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasskeyRemovalTransaction {
    private final PasskeySettings passkeySettings;
    private final PersonPasskeyRepository personPasskeyRepository;
    private final IdentityAuditRecorder identityAuditRecorder;

    public PasskeyRemovalTransaction(PasskeySettings passkeySettings, PersonPasskeyRepository personPasskeyRepository,
                                     IdentityAuditRecorder identityAuditRecorder) {
        this.passkeySettings = passkeySettings;
        this.personPasskeyRepository = personPasskeyRepository;
        this.identityAuditRecorder = identityAuditRecorder;
    }

    @Transactional
    public void remove(Long personId, Long passkeyId) {
        passkeySettings.requireEnabled();
        PersonPasskey passkey = personPasskeyRepository.findByIdAndPersonId(passkeyId, personId)
                .filter(candidate -> candidate.getRevokedAt() == null)
                .orElseThrow(PasskeyNotFoundException::new);
        personPasskeyRepository.delete(passkey);
        identityAuditRecorder.recordPasskeyRemoved(passkey);
    }
}

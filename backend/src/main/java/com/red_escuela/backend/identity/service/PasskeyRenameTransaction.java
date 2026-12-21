package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.dto.PasskeyItemResponse;
import com.red_escuela.backend.identity.entity.PersonPasskey;
import com.red_escuela.backend.identity.exception.PasskeyNameTakenException;
import com.red_escuela.backend.identity.exception.PasskeyNotFoundException;
import com.red_escuela.backend.identity.repository.PersonPasskeyRepository;
import com.red_escuela.backend.identity.specialist.IdentityAuditRecorder;
import com.red_escuela.backend.identity.specialist.PasskeyItemAssembler;
import com.red_escuela.backend.identity.specialist.PasskeySettings;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasskeyRenameTransaction {
    private final PasskeySettings passkeySettings;
    private final PersonPasskeyRepository personPasskeyRepository;
    private final PasskeyItemAssembler passkeyItemAssembler;
    private final IdentityAuditRecorder identityAuditRecorder;

    public PasskeyRenameTransaction(PasskeySettings passkeySettings, PersonPasskeyRepository personPasskeyRepository,
                                    PasskeyItemAssembler passkeyItemAssembler, IdentityAuditRecorder identityAuditRecorder) {
        this.passkeySettings = passkeySettings;
        this.personPasskeyRepository = personPasskeyRepository;
        this.passkeyItemAssembler = passkeyItemAssembler;
        this.identityAuditRecorder = identityAuditRecorder;
    }

    @Transactional
    public PasskeyItemResponse rename(Long personId, Long passkeyId, String deviceName) {
        passkeySettings.requireEnabled();
        PersonPasskey passkey = personPasskeyRepository.findByIdAndPersonId(passkeyId, personId)
                .filter(candidate -> candidate.getRevokedAt() == null)
                .orElseThrow(PasskeyNotFoundException::new);
        String trimmed = deviceName.trim();
        if (personPasskeyRepository.existsActiveWithName(personId, trimmed, passkeyId)) {
            throw new PasskeyNameTakenException();
        }
        passkey.setDeviceName(trimmed);
        identityAuditRecorder.recordPasskeyRenamed(passkey);
        return passkeyItemAssembler.assemble(passkey);
    }
}

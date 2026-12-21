package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.dto.PasskeyListResponse;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonMfa;
import com.red_escuela.backend.identity.entity.PersonPasskey;
import com.red_escuela.backend.identity.entity.PersonPasskeyHandle;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.repository.PersonMfaRepository;
import com.red_escuela.backend.identity.repository.PersonPasskeyHandleRepository;
import com.red_escuela.backend.identity.repository.PersonPasskeyRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.specialist.MfaPolicy;
import com.red_escuela.backend.identity.specialist.PasskeyItemAssembler;
import com.red_escuela.backend.identity.specialist.PasskeyPasswordWindowPolicy;
import com.red_escuela.backend.identity.specialist.PasskeySettings;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class OwnPasskeysReader {
    private final PasskeySettings passkeySettings;
    private final PersonRepository personRepository;
    private final PersonPasskeyRepository personPasskeyRepository;
    private final PersonPasskeyHandleRepository personPasskeyHandleRepository;
    private final PersonMfaRepository personMfaRepository;
    private final MfaPolicy mfaPolicy;
    private final PasskeyItemAssembler passkeyItemAssembler;
    private final PasskeyPasswordWindowPolicy passkeyPasswordWindowPolicy;

    public OwnPasskeysReader(PasskeySettings passkeySettings, PersonRepository personRepository,
                             PersonPasskeyRepository personPasskeyRepository,
                             PersonPasskeyHandleRepository personPasskeyHandleRepository, PersonMfaRepository personMfaRepository,
                             MfaPolicy mfaPolicy, PasskeyItemAssembler passkeyItemAssembler,
                             PasskeyPasswordWindowPolicy passkeyPasswordWindowPolicy) {
        this.passkeySettings = passkeySettings;
        this.personRepository = personRepository;
        this.personPasskeyRepository = personPasskeyRepository;
        this.personPasskeyHandleRepository = personPasskeyHandleRepository;
        this.personMfaRepository = personMfaRepository;
        this.mfaPolicy = mfaPolicy;
        this.passkeyItemAssembler = passkeyItemAssembler;
        this.passkeyPasswordWindowPolicy = passkeyPasswordWindowPolicy;
    }

    @Transactional(readOnly = true)
    public PasskeyListResponse read(Long personId) {
        passkeySettings.requireEnabled();
        Person person = personRepository.findById(personId).orElseThrow(() -> new PersonNotFoundException(personId));
        Optional<PersonPasskeyHandle> handle = personPasskeyHandleRepository.findById(personId);
        boolean requireMfaCode = handle.map(PersonPasskeyHandle::isRequireMfaCode).orElse(false);
        List<PersonPasskey> passkeys = personPasskeyRepository.findByPersonIdAndRpIdAndRevokedAtIsNull(personId, passkeySettings.rpId());
        LocalDateTime expiresAt = passkeys.isEmpty() ? null
                : handle.flatMap(found -> passkeyPasswordWindowPolicy.passwordRequiredAt(person, found)).orElse(null);
        boolean mfaEnabled = personMfaRepository.findById(personId).map(PersonMfa::isConfirmed).orElse(false);
        return new PasskeyListResponse(requireMfaCode, mfaEnabled, mfaPolicy.roleRequires(person), expiresAt,
                passkeys.stream()
                        .sorted(Comparator.comparing(PersonPasskey::getCreatedAt).thenComparing(PersonPasskey::getId))
                        .map(passkeyItemAssembler::assemble)
                        .toList());
    }
}

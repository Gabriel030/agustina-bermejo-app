package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.dto.PasskeySettingsCommand;
import com.red_escuela.backend.identity.dto.PasskeySettingsResponse;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonMfa;
import com.red_escuela.backend.identity.entity.PersonPasskeyHandle;
import com.red_escuela.backend.identity.exception.InvalidCurrentPasswordException;
import com.red_escuela.backend.identity.exception.MfaNotEnabledException;
import com.red_escuela.backend.identity.exception.MfaRequiredByRoleException;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.repository.PersonMfaRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.specialist.CurrentPasswordVerifier;
import com.red_escuela.backend.identity.specialist.MfaPolicy;
import com.red_escuela.backend.identity.specialist.PasskeySettings;
import com.red_escuela.backend.identity.specialist.PasskeyUserHandleProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasskeySettingsTransaction {
    private final PasskeySettings passkeySettings;
    private final PersonRepository personRepository;
    private final PersonMfaRepository personMfaRepository;
    private final MfaPolicy mfaPolicy;
    private final CurrentPasswordVerifier currentPasswordVerifier;
    private final PasskeyUserHandleProvider passkeyUserHandleProvider;

    public PasskeySettingsTransaction(PasskeySettings passkeySettings, PersonRepository personRepository,
                                      PersonMfaRepository personMfaRepository, MfaPolicy mfaPolicy,
                                      CurrentPasswordVerifier currentPasswordVerifier,
                                      PasskeyUserHandleProvider passkeyUserHandleProvider) {
        this.passkeySettings = passkeySettings;
        this.personRepository = personRepository;
        this.personMfaRepository = personMfaRepository;
        this.mfaPolicy = mfaPolicy;
        this.currentPasswordVerifier = currentPasswordVerifier;
        this.passkeyUserHandleProvider = passkeyUserHandleProvider;
    }

    @Transactional(noRollbackFor = InvalidCurrentPasswordException.class)
    public PasskeySettingsResponse update(PasskeySettingsCommand command) {
        passkeySettings.requireEnabled();
        Person person = personRepository.findById(command.personId()).orElseThrow(() -> new PersonNotFoundException(command.personId()));
        if (command.requireMfaCode()) {
            requireConfirmedMfa(person.getId());
        } else {
            if (mfaPolicy.roleRequires(person)) {
                throw new MfaRequiredByRoleException();
            }
            currentPasswordVerifier.requireMatchesWhenPasswordIsSet(person, command.currentPassword());
        }
        PersonPasskeyHandle handle = passkeyUserHandleProvider.handleOf(person.getId());
        handle.setRequireMfaCode(command.requireMfaCode());
        return new PasskeySettingsResponse(handle.isRequireMfaCode());
    }

    private void requireConfirmedMfa(Long personId) {
        if (!personMfaRepository.findById(personId).map(PersonMfa::isConfirmed).orElse(false)) {
            throw new MfaNotEnabledException();
        }
    }
}

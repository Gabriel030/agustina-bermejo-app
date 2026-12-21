package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.dto.PasskeyRegistrationOptionsCommand;
import com.red_escuela.backend.identity.dto.PasskeyRegistrationOptionsResponse;
import com.red_escuela.backend.identity.entity.PasskeyChallengePurpose;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonPasskeyHandle;
import com.red_escuela.backend.identity.exception.PasskeyLimitReachedException;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.repository.PersonPasskeyRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.specialist.CurrentPasswordVerifier;
import com.red_escuela.backend.identity.specialist.IssuedPasskeyChallenge;
import com.red_escuela.backend.identity.specialist.PasskeyChallengeStore;
import com.red_escuela.backend.identity.specialist.PasskeyRelyingParty;
import com.red_escuela.backend.identity.specialist.PasskeySettings;
import com.red_escuela.backend.identity.specialist.PasskeyUserHandleProvider;
import com.yubico.webauthn.RelyingParty;
import com.yubico.webauthn.StartRegistrationOptions;
import com.yubico.webauthn.data.AuthenticatorSelectionCriteria;
import com.yubico.webauthn.data.ByteArray;
import com.yubico.webauthn.data.PublicKeyCredentialCreationOptions;
import com.yubico.webauthn.data.ResidentKeyRequirement;
import com.yubico.webauthn.data.UserIdentity;
import com.yubico.webauthn.data.UserVerificationRequirement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

@Service
public class PasskeyRegistrationOptionsTransaction {
    private final PasskeyRelyingParty passkeyRelyingParty;
    private final PasskeySettings passkeySettings;
    private final PersonRepository personRepository;
    private final PersonPasskeyRepository personPasskeyRepository;
    private final CurrentPasswordVerifier currentPasswordVerifier;
    private final PasskeyUserHandleProvider passkeyUserHandleProvider;
    private final PasskeyChallengeStore passkeyChallengeStore;
    private final ObjectMapper objectMapper;

    public PasskeyRegistrationOptionsTransaction(PasskeyRelyingParty passkeyRelyingParty, PasskeySettings passkeySettings,
                                                 PersonRepository personRepository, PersonPasskeyRepository personPasskeyRepository,
                                                 CurrentPasswordVerifier currentPasswordVerifier,
                                                 PasskeyUserHandleProvider passkeyUserHandleProvider,
                                                 PasskeyChallengeStore passkeyChallengeStore, ObjectMapper objectMapper) {
        this.passkeyRelyingParty = passkeyRelyingParty;
        this.passkeySettings = passkeySettings;
        this.personRepository = personRepository;
        this.personPasskeyRepository = personPasskeyRepository;
        this.currentPasswordVerifier = currentPasswordVerifier;
        this.passkeyUserHandleProvider = passkeyUserHandleProvider;
        this.passkeyChallengeStore = passkeyChallengeStore;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public PasskeyRegistrationOptionsResponse start(PasskeyRegistrationOptionsCommand command) {
        RelyingParty relyingParty = passkeyRelyingParty.get();
        Person person = personRepository.findById(command.personId()).orElseThrow(() -> new PersonNotFoundException(command.personId()));
        currentPasswordVerifier.requireMatchesWhenPasswordIsSet(person, command.currentPassword());
        if (personPasskeyRepository.countByPersonIdAndRpIdAndRevokedAtIsNull(person.getId(), passkeySettings.rpId())
                >= passkeySettings.maxPerPerson()) {
            throw new PasskeyLimitReachedException();
        }
        PersonPasskeyHandle handle = passkeyUserHandleProvider.handleOf(person.getId());
        PublicKeyCredentialCreationOptions options = relyingParty.startRegistration(StartRegistrationOptions.builder()
                        .user(userIdentity(String.valueOf(person.getId()), person, handle))
                        .authenticatorSelection(AuthenticatorSelectionCriteria.builder()
                                .residentKey(ResidentKeyRequirement.REQUIRED)
                                .userVerification(UserVerificationRequirement.REQUIRED)
                                .build())
                        .timeout(passkeySettings.challengeSeconds() * 1000L)
                        .build())
                .toBuilder()
                .user(userIdentity(person.getUsername() == null || person.getUsername().isBlank() ? String.valueOf(person.getId()) : person.getUsername(), person, handle))
                .build();
        try {
            IssuedPasskeyChallenge challenge = passkeyChallengeStore.issue(PasskeyChallengePurpose.REGISTER, person.getId(),
                    options.toJson(), command.ipAddress());
            return new PasskeyRegistrationOptionsResponse(challenge.challengeId(), publicKeyOf(options.toCredentialsCreateJson()));
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("No se pudieron serializar las opciones de registro de passkey", e);
        }
    }

    private Map<String, Object> publicKeyOf(String credentialsCreateJson) {
        return objectMapper.convertValue(objectMapper.readTree(credentialsCreateJson).get("publicKey"),
                new TypeReference<Map<String, Object>>() {
                });
    }

    private UserIdentity userIdentity(String name, Person person, PersonPasskeyHandle handle) {
        String displayName = ((person.getName() == null ? "" : person.getName()) + " "
                + (person.getLastname() == null ? "" : person.getLastname())).trim();
        return UserIdentity.builder()
                .name(name)
                .displayName(displayName.isEmpty() ? name : displayName)
                .id(new ByteArray(handle.getUserHandle()))
                .build();
    }
}

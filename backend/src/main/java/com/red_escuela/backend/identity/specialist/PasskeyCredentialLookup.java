package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.PersonPasskey;
import com.red_escuela.backend.identity.repository.PersonPasskeyHandleRepository;
import com.red_escuela.backend.identity.repository.PersonPasskeyRepository;
import com.yubico.webauthn.CredentialRepository;
import com.yubico.webauthn.RegisteredCredential;
import com.yubico.webauthn.data.ByteArray;
import com.yubico.webauthn.data.PublicKeyCredentialDescriptor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class PasskeyCredentialLookup implements CredentialRepository {
    private final PersonPasskeyRepository personPasskeyRepository;
    private final PersonPasskeyHandleRepository personPasskeyHandleRepository;
    private final PasskeySettings passkeySettings;

    public PasskeyCredentialLookup(PersonPasskeyRepository personPasskeyRepository,
                                   PersonPasskeyHandleRepository personPasskeyHandleRepository,
                                   PasskeySettings passkeySettings) {
        this.personPasskeyRepository = personPasskeyRepository;
        this.personPasskeyHandleRepository = personPasskeyHandleRepository;
        this.passkeySettings = passkeySettings;
    }

    @Override
    @Transactional(readOnly = true)
    public Set<PublicKeyCredentialDescriptor> getCredentialIdsForUsername(String username) {
        return parsePersonId(username)
                .map(personId -> personPasskeyRepository.findByPersonIdAndRpIdAndRevokedAtIsNull(personId, passkeySettings.rpId()))
                .orElse(List.of())
                .stream()
                .map(passkey -> PublicKeyCredentialDescriptor.builder().id(new ByteArray(passkey.getCredentialId())).build())
                .collect(Collectors.toSet());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ByteArray> getUserHandleForUsername(String username) {
        return parsePersonId(username)
                .flatMap(personPasskeyHandleRepository::findById)
                .map(handle -> new ByteArray(handle.getUserHandle()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> getUsernameForUserHandle(ByteArray userHandle) {
        return personPasskeyHandleRepository.findByUserHandle(userHandle.getBytes())
                .map(handle -> String.valueOf(handle.getPersonId()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RegisteredCredential> lookup(ByteArray credentialId, ByteArray userHandle) {
        return activePasskey(credentialId)
                .filter(passkey -> ownedBy(passkey, userHandle))
                .map(passkey -> toRegisteredCredential(passkey, userHandle));
    }

    @Override
    @Transactional(readOnly = true)
    public Set<RegisteredCredential> lookupAll(ByteArray credentialId) {
        return activePasskey(credentialId)
                .flatMap(passkey -> personPasskeyHandleRepository.findById(passkey.getPersonId())
                        .map(handle -> toRegisteredCredential(passkey, new ByteArray(handle.getUserHandle()))))
                .map(Set::of)
                .orElse(Set.of());
    }

    private Optional<PersonPasskey> activePasskey(ByteArray credentialId) {
        return personPasskeyRepository.findByCredentialIdAndRpIdAndRevokedAtIsNull(credentialId.getBytes(), passkeySettings.rpId());
    }

    private boolean ownedBy(PersonPasskey passkey, ByteArray userHandle) {
        return personPasskeyHandleRepository.findById(passkey.getPersonId())
                .map(handle -> new ByteArray(handle.getUserHandle()).equals(userHandle))
                .orElse(false);
    }

    private static RegisteredCredential toRegisteredCredential(PersonPasskey passkey, ByteArray userHandle) {
        return RegisteredCredential.builder()
                .credentialId(new ByteArray(passkey.getCredentialId()))
                .userHandle(userHandle)
                .publicKeyCose(new ByteArray(passkey.getPublicKeyCose()))
                .signatureCount(passkey.getSignCount())
                .build();
    }

    private static Optional<Long> parsePersonId(String username) {
        try {
            return Optional.of(Long.parseLong(username));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}

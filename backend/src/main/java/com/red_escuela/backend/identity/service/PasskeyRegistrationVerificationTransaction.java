package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.dto.PasskeyItemResponse;
import com.red_escuela.backend.identity.dto.PasskeyRegistrationCommand;
import com.red_escuela.backend.identity.entity.PasskeyChallengePurpose;
import com.red_escuela.backend.identity.entity.PersonPasskey;
import com.red_escuela.backend.identity.exception.InvalidPasskeyChallengeException;
import com.red_escuela.backend.identity.exception.PasskeyAlreadyRegisteredException;
import com.red_escuela.backend.identity.exception.PasskeyLimitReachedException;
import com.red_escuela.backend.identity.exception.PasskeyNameTakenException;
import com.red_escuela.backend.identity.repository.PersonPasskeyRepository;
import com.red_escuela.backend.identity.specialist.ConsumedPasskeyChallenge;
import com.red_escuela.backend.identity.specialist.IdentityAuditRecorder;
import com.red_escuela.backend.identity.specialist.PasskeyChallengeStore;
import com.red_escuela.backend.identity.specialist.PasskeyItemAssembler;
import com.red_escuela.backend.identity.specialist.PasskeyRelyingParty;
import com.red_escuela.backend.identity.specialist.PasskeySettings;
import com.red_escuela.backend.identity.specialist.PasskeyUserAgentSummarizer;
import com.red_escuela.backend.shared.time.ApplicationTime;
import com.yubico.webauthn.FinishRegistrationOptions;
import com.yubico.webauthn.RegistrationResult;
import com.yubico.webauthn.RelyingParty;
import com.yubico.webauthn.data.AuthenticatorAttestationResponse;
import com.yubico.webauthn.data.AuthenticatorTransport;
import com.yubico.webauthn.data.ByteArray;
import com.yubico.webauthn.data.ClientRegistrationExtensionOutputs;
import com.yubico.webauthn.data.PublicKeyCredential;
import com.yubico.webauthn.data.PublicKeyCredentialCreationOptions;
import com.yubico.webauthn.exception.RegistrationFailedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PasskeyRegistrationVerificationTransaction {
    private static final int MAX_DEVICE_NAME_LENGTH = 60;

    private final PasskeyRelyingParty passkeyRelyingParty;
    private final PasskeySettings passkeySettings;
    private final PersonPasskeyRepository personPasskeyRepository;
    private final PasskeyChallengeStore passkeyChallengeStore;
    private final PasskeyUserAgentSummarizer passkeyUserAgentSummarizer;
    private final PasskeyItemAssembler passkeyItemAssembler;
    private final IdentityAuditRecorder identityAuditRecorder;
    private final ObjectMapper objectMapper;

    public PasskeyRegistrationVerificationTransaction(PasskeyRelyingParty passkeyRelyingParty, PasskeySettings passkeySettings,
                                                      PersonPasskeyRepository personPasskeyRepository,
                                                      PasskeyChallengeStore passkeyChallengeStore,
                                                      PasskeyUserAgentSummarizer passkeyUserAgentSummarizer,
                                                      PasskeyItemAssembler passkeyItemAssembler,
                                                      IdentityAuditRecorder identityAuditRecorder, ObjectMapper objectMapper) {
        this.passkeyRelyingParty = passkeyRelyingParty;
        this.passkeySettings = passkeySettings;
        this.personPasskeyRepository = personPasskeyRepository;
        this.passkeyChallengeStore = passkeyChallengeStore;
        this.passkeyUserAgentSummarizer = passkeyUserAgentSummarizer;
        this.passkeyItemAssembler = passkeyItemAssembler;
        this.identityAuditRecorder = identityAuditRecorder;
        this.objectMapper = objectMapper;
    }

    @Transactional(noRollbackFor = {InvalidPasskeyChallengeException.class, PasskeyAlreadyRegisteredException.class})
    public PasskeyItemResponse verify(PasskeyRegistrationCommand command) {
        RelyingParty relyingParty = passkeyRelyingParty.get();
        String deviceName = command.deviceName() == null ? "" : command.deviceName().trim();
        if (deviceName.isEmpty() || deviceName.length() > MAX_DEVICE_NAME_LENGTH) {
            throw new InvalidPasskeyChallengeException();
        }
        if (personPasskeyRepository.countByPersonIdAndRpIdAndRevokedAtIsNull(command.personId(), passkeySettings.rpId())
                >= passkeySettings.maxPerPerson()) {
            throw new PasskeyLimitReachedException();
        }
        if (personPasskeyRepository.existsActiveWithName(command.personId(), deviceName, null)) {
            throw new PasskeyNameTakenException();
        }
        ConsumedPasskeyChallenge challenge = passkeyChallengeStore.consume(command.challengeId(), PasskeyChallengePurpose.REGISTER)
                .filter(consumed -> command.personId().equals(consumed.personId()))
                .orElseThrow(InvalidPasskeyChallengeException::new);
        PublicKeyCredential<AuthenticatorAttestationResponse, ClientRegistrationExtensionOutputs> credential = parse(command);
        if (personPasskeyRepository.existsByCredentialId(credential.getId().getBytes())) {
            throw new PasskeyAlreadyRegisteredException();
        }
        RegistrationResult result = finish(relyingParty, challenge, credential);
        if (!result.isUserVerified()) {
            throw new InvalidPasskeyChallengeException();
        }
        PersonPasskey passkey = personPasskeyRepository.save(PersonPasskey.builder()
                .personId(command.personId())
                .rpId(passkeySettings.rpId())
                .credentialId(result.getKeyId().getId().getBytes())
                .publicKeyCose(result.getPublicKeyCose().getBytes())
                .signCount(result.getSignatureCount())
                .aaguid(aaguidOf(result.getAaguid()))
                .transports(transportsOf(credential))
                .backupEligible(result.isBackupEligible())
                .backupState(result.isBackedUp())
                .deviceName(deviceName)
                .userAgentSummary(passkeyUserAgentSummarizer.summarize(command.userAgent()).orElse(null))
                .createdAt(ApplicationTime.now())
                .build());
        identityAuditRecorder.recordPasskeyRegistered(passkey);
        return passkeyItemAssembler.assemble(passkey);
    }

    private PublicKeyCredential<AuthenticatorAttestationResponse, ClientRegistrationExtensionOutputs> parse(PasskeyRegistrationCommand command) {
        try {
            return PublicKeyCredential.parseRegistrationResponseJson(objectMapper.writeValueAsString(command.credential()));
        } catch (IOException | JacksonException | IllegalArgumentException e) {
            throw new InvalidPasskeyChallengeException();
        }
    }

    private RegistrationResult finish(RelyingParty relyingParty, ConsumedPasskeyChallenge challenge,
                                      PublicKeyCredential<AuthenticatorAttestationResponse, ClientRegistrationExtensionOutputs> credential) {
        try {
            return relyingParty.finishRegistration(FinishRegistrationOptions.builder()
                    .request(PublicKeyCredentialCreationOptions.fromJson(challenge.optionsJson()))
                    .response(credential)
                    .build());
        } catch (RegistrationFailedException | IOException | IllegalArgumentException e) {
            throw new InvalidPasskeyChallengeException();
        }
    }

    private static UUID aaguidOf(ByteArray aaguid) {
        ByteBuffer buffer = ByteBuffer.wrap(aaguid.getBytes());
        if (buffer.remaining() != 16) {
            return null;
        }
        UUID value = new UUID(buffer.getLong(), buffer.getLong());
        return value.getMostSignificantBits() == 0 && value.getLeastSignificantBits() == 0 ? null : value;
    }

    private static String transportsOf(PublicKeyCredential<AuthenticatorAttestationResponse, ClientRegistrationExtensionOutputs> credential) {
        String transports = credential.getResponse().getTransports().stream()
                .map(AuthenticatorTransport::getId)
                .collect(Collectors.joining(","));
        return transports.isEmpty() ? null : transports;
    }
}

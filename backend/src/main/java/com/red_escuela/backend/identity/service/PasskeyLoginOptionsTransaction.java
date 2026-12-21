package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.dto.PasskeyLoginOptionsResponse;
import com.red_escuela.backend.identity.entity.PasskeyChallengePurpose;
import com.red_escuela.backend.identity.specialist.IssuedPasskeyChallenge;
import com.red_escuela.backend.identity.specialist.PasskeyChallengeStore;
import com.red_escuela.backend.identity.specialist.PasskeyRelyingParty;
import com.red_escuela.backend.identity.specialist.PasskeySettings;
import com.yubico.webauthn.AssertionRequest;
import com.yubico.webauthn.StartAssertionOptions;
import com.yubico.webauthn.data.UserVerificationRequirement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

@Service
public class PasskeyLoginOptionsTransaction {
    private final PasskeyRelyingParty passkeyRelyingParty;
    private final PasskeySettings passkeySettings;
    private final PasskeyChallengeStore passkeyChallengeStore;
    private final ObjectMapper objectMapper;

    public PasskeyLoginOptionsTransaction(PasskeyRelyingParty passkeyRelyingParty, PasskeySettings passkeySettings,
                                          PasskeyChallengeStore passkeyChallengeStore, ObjectMapper objectMapper) {
        this.passkeyRelyingParty = passkeyRelyingParty;
        this.passkeySettings = passkeySettings;
        this.passkeyChallengeStore = passkeyChallengeStore;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public PasskeyLoginOptionsResponse start(String ipAddress) {
        AssertionRequest request = passkeyRelyingParty.get().startAssertion(StartAssertionOptions.builder()
                .userVerification(UserVerificationRequirement.REQUIRED)
                .timeout(passkeySettings.challengeSeconds() * 1000L)
                .build());
        try {
            IssuedPasskeyChallenge challenge = passkeyChallengeStore.issue(PasskeyChallengePurpose.LOGIN, null, request.toJson(), ipAddress);
            return new PasskeyLoginOptionsResponse(challenge.challengeId(), publicKeyOf(request.toCredentialsGetJson()));
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("No se pudieron serializar las opciones de ingreso con passkey", e);
        }
    }

    private Map<String, Object> publicKeyOf(String credentialsGetJson) {
        return objectMapper.convertValue(objectMapper.readTree(credentialsGetJson).get("publicKey"),
                new TypeReference<Map<String, Object>>() {
                });
    }
}

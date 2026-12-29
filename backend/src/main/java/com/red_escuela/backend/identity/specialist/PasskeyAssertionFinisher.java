package com.red_escuela.backend.identity.specialist;

import com.yubico.webauthn.AssertionRequest;
import com.yubico.webauthn.AssertionResult;
import com.yubico.webauthn.FinishAssertionOptions;
import com.yubico.webauthn.data.AuthenticatorAssertionResponse;
import com.yubico.webauthn.data.ClientAssertionExtensionOutputs;
import com.yubico.webauthn.data.PublicKeyCredential;
import com.yubico.webauthn.exception.AssertionFailedException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;

@Component
public class PasskeyAssertionFinisher {

    private final PasskeyRelyingParty passkeyRelyingParty;
    private final ObjectMapper objectMapper;

    public PasskeyAssertionFinisher(PasskeyRelyingParty passkeyRelyingParty, ObjectMapper objectMapper) {
        this.passkeyRelyingParty = passkeyRelyingParty;
        this.objectMapper = objectMapper;
    }

    public Optional<AssertionResult> finish(ConsumedPasskeyChallenge challenge, Map<String, Object> credentialJson) {
        try {
            PublicKeyCredential<AuthenticatorAssertionResponse, ClientAssertionExtensionOutputs> credential =
                    PublicKeyCredential.parseAssertionResponseJson(objectMapper.writeValueAsString(credentialJson));
            return Optional.of(passkeyRelyingParty.get().finishAssertion(FinishAssertionOptions.builder()
                    .request(AssertionRequest.fromJson(challenge.optionsJson()))
                    .response(credential)
                    .build()));
        } catch (AssertionFailedException | IOException | JacksonException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}

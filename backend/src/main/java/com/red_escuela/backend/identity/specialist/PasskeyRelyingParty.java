package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.exception.PasskeyNotAvailableException;
import com.yubico.webauthn.RelyingParty;
import com.yubico.webauthn.data.RelyingPartyIdentity;
import org.springframework.stereotype.Component;

@Component
public class PasskeyRelyingParty {
    private final RelyingParty relyingParty;

    public PasskeyRelyingParty(PasskeySettings passkeySettings, PasskeyCredentialLookup passkeyCredentialLookup) {
        this.relyingParty = passkeySettings.enabled() ? build(passkeySettings, passkeyCredentialLookup) : null;
    }

    public RelyingParty get() {
        if (relyingParty == null) {
            throw new PasskeyNotAvailableException();
        }
        return relyingParty;
    }

    private static RelyingParty build(PasskeySettings passkeySettings, PasskeyCredentialLookup passkeyCredentialLookup) {
        return RelyingParty.builder()
                .identity(RelyingPartyIdentity.builder().id(passkeySettings.rpId()).name(passkeySettings.rpName()).build())
                .credentialRepository(passkeyCredentialLookup)
                .origins(passkeySettings.allowedOrigins())
                .validateSignatureCounter(false)
                .build();
    }
}

package com.red_escuela.backend.platform.api;

import com.red_escuela.backend.platform.specialist.InstituteCredentialAuthenticator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class InstituteCredentialVerifier {

    private final InstituteCredentialAuthenticator credentialAuthenticator;

    public InstituteCredentialVerifier(InstituteCredentialAuthenticator credentialAuthenticator) {
        this.credentialAuthenticator = credentialAuthenticator;
    }

    public Long requireInstituteIdOf(String rawCredential) {
        return credentialAuthenticator.authenticate(rawCredential);
    }
}

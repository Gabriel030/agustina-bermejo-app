package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.platform.api.InstituteCredentialVerifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class FeedbackInstituteAuthenticator {

    private final InstituteCredentialVerifier instituteCredentialVerifier;

    public FeedbackInstituteAuthenticator(InstituteCredentialVerifier instituteCredentialVerifier) {
        this.instituteCredentialVerifier = instituteCredentialVerifier;
    }

    public Long requireInstituteIdOf(String credential) {
        return instituteCredentialVerifier.requireInstituteIdOf(credential);
    }
}

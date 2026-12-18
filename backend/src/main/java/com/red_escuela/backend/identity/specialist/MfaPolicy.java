package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class MfaPolicy {
    private final boolean platformAdminRequired;

    public MfaPolicy(@Value("${app.mfa.platform-admin.required:false}") boolean platformAdminRequired, MfaCrypto mfaCrypto) {
        if (platformAdminRequired && !mfaCrypto.isConfigured()) {
            throw new IllegalStateException("app.mfa.platform-admin.required exige definir app.mfa.encryption-key (MFA_ENCRYPTION_KEY)");
        }
        this.platformAdminRequired = platformAdminRequired;
    }

    public boolean requiresMfa(Person person) {
        return platformAdminRequired && person.getRoles().stream()
                .map(Role::getName)
                .anyMatch(PlatformAdminProvisioner.ROLE_NAME::equals);
    }
}

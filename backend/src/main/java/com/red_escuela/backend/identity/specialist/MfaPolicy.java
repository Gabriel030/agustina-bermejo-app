package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonMfa;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.repository.PersonMfaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class MfaPolicy {
    private final boolean platformAdminRequired;
    private final PersonMfaRepository personMfaRepository;

    public MfaPolicy(@Value("${app.mfa.platform-admin.required:false}") boolean platformAdminRequired, MfaCrypto mfaCrypto,
                     PersonMfaRepository personMfaRepository) {
        if (platformAdminRequired && !mfaCrypto.isConfigured()) {
            throw new IllegalStateException("app.mfa.platform-admin.required exige definir app.mfa.encryption-key (MFA_ENCRYPTION_KEY)");
        }
        this.platformAdminRequired = platformAdminRequired;
        this.personMfaRepository = personMfaRepository;
    }

    public boolean roleRequires(Person person) {
        return platformAdminRequired && person.getRoles().stream()
                .map(Role::getName)
                .anyMatch(PlatformAdminProvisioner.ROLE_NAME::equals);
    }

    public boolean requiresMfa(Person person) {
        return roleRequires(person) || personMfaRepository.findById(person.getId()).map(PersonMfa::isConfirmed).orElse(false);
    }
}

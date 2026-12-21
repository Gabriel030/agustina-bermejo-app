package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonPasskeyHandle;
import org.springframework.stereotype.Component;

@Component
public class PasskeyMfaPolicy {
    private final MfaPolicy mfaPolicy;
    private final PasskeySettings passkeySettings;

    public PasskeyMfaPolicy(MfaPolicy mfaPolicy, PasskeySettings passkeySettings) {
        this.mfaPolicy = mfaPolicy;
        this.passkeySettings = passkeySettings;
    }

    public boolean requiresCodeAfterPasskey(Person person, PersonPasskeyHandle handle) {
        if (mfaPolicy.roleRequires(person)) {
            return true;
        }
        if (!mfaPolicy.requiresMfa(person)) {
            return false;
        }
        return !passkeySettings.satisfiesMfa() || handle.isRequireMfaCode();
    }
}

package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonPasskeyHandle;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Optional;

@Component
public class PasskeyPasswordWindowPolicy {
    private final PasskeySettings passkeySettings;

    public PasskeyPasswordWindowPolicy(PasskeySettings passkeySettings) {
        this.passkeySettings = passkeySettings;
    }

    public Optional<LocalDateTime> passwordRequiredAt(Person person, PersonPasskeyHandle handle) {
        if (passkeySettings.maxDaysWithoutPassword() == 0 || person.getPassword() == null) {
            return Optional.empty();
        }
        return Optional.of(handle.getLastPasswordLoginAt().plusDays(passkeySettings.maxDaysWithoutPassword()));
    }

    public boolean isPasswordRequired(Person person, PersonPasskeyHandle handle) {
        return passwordRequiredAt(person, handle).filter(limit -> ApplicationTime.now().isAfter(limit)).isPresent();
    }
}

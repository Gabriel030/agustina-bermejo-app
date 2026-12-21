package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.PersonPasskeyHandle;
import com.red_escuela.backend.identity.repository.PersonPasskeyHandleRepository;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class PasskeyUserHandleProvider {
    private static final int USER_HANDLE_BYTES = 32;

    private final PersonPasskeyHandleRepository personPasskeyHandleRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public PasskeyUserHandleProvider(PersonPasskeyHandleRepository personPasskeyHandleRepository) {
        this.personPasskeyHandleRepository = personPasskeyHandleRepository;
    }

    public PersonPasskeyHandle handleOf(Long personId) {
        byte[] candidate = new byte[USER_HANDLE_BYTES];
        secureRandom.nextBytes(candidate);
        personPasskeyHandleRepository.insertIfAbsent(personId, candidate, ApplicationTime.now());
        return personPasskeyHandleRepository.findById(personId).orElseThrow();
    }
}

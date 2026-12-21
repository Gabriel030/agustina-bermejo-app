package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.repository.PersonPasskeyHandleRepository;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Component;

@Component
public class PasskeyPasswordLoginRecorder {
    private final PersonPasskeyHandleRepository personPasskeyHandleRepository;

    public PasskeyPasswordLoginRecorder(PersonPasskeyHandleRepository personPasskeyHandleRepository) {
        this.personPasskeyHandleRepository = personPasskeyHandleRepository;
    }

    public void record(Long personId) {
        personPasskeyHandleRepository.markPasswordLogin(personId, ApplicationTime.now());
    }
}

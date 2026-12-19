package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.exception.EmailNotVerifiedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class VerifiedEmailRequirement {

    private final CurrentActorFinder currentActorFinder;

    public VerifiedEmailRequirement(CurrentActorFinder currentActorFinder) {
        this.currentActorFinder = currentActorFinder;
    }

    public void requireForCurrentPerson() {
        if (Boolean.FALSE.equals(currentActorFinder.currentPerson().getEmailVerified())) {
            throw new EmailNotVerifiedException();
        }
    }

    public void requireForPerson(Person person) {
        if (Boolean.FALSE.equals(person.getEmailVerified())) {
            throw new EmailNotVerifiedException();
        }
    }
}

package com.red_escuela.backend.billing.account.service;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.domain.statemachine.StatusChangeActor;
import org.springframework.stereotype.Component;

@Component
public class CurrentAccountActorResolver {
    private final CurrentActorFinder currentActorFinder;

    public CurrentAccountActorResolver(CurrentActorFinder currentActorFinder) {
        this.currentActorFinder = currentActorFinder;
    }

    public StatusChangeActor resolveCurrentPersonAsActor() {
        return new StatusChangeActor(currentActorFinder.currentPersonId(), null);
    }
}

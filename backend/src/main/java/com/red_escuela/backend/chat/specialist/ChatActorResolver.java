package com.red_escuela.backend.chat.specialist;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Component;

@Component
public class ChatActorResolver {

    private final CurrentActorFinder currentActorFinder;

    public ChatActorResolver(CurrentActorFinder currentActorFinder) {
        this.currentActorFinder = currentActorFinder;
    }

    public Long currentPersonId() {
        return currentActorFinder.currentPersonId();
    }
}

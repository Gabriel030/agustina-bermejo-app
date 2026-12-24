package com.red_escuela.backend.releasenotes.specialist;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.api.PersonRoleNamesFinder;
import com.red_escuela.backend.releasenotes.domain.ReleaseNoteViewer;
import com.red_escuela.backend.releasenotes.exception.ReleaseNoteRoleNotHeldException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class ReleaseNoteViewerResolver {

    private final CurrentActorFinder currentActorFinder;
    private final PersonRoleNamesFinder personRoleNamesFinder;

    public ReleaseNoteViewerResolver(CurrentActorFinder currentActorFinder, PersonRoleNamesFinder personRoleNamesFinder) {
        this.currentActorFinder = currentActorFinder;
        this.personRoleNamesFinder = personRoleNamesFinder;
    }

    public ReleaseNoteViewer resolveCurrentViewerHolding(String role) {
        Long personId = currentActorFinder.currentPersonId();
        String normalizedRole = role.trim().toUpperCase(Locale.ROOT);
        List<String> roleNames = personRoleNamesFinder.findRoleNamesByPersonId(List.of(personId)).getOrDefault(personId, List.of());
        boolean holdsRole = roleNames.contains(normalizedRole);
        if (!holdsRole) {
            throw ReleaseNoteRoleNotHeldException.of(personId, normalizedRole);
        }
        return new ReleaseNoteViewer(personId, normalizedRole);
    }
}

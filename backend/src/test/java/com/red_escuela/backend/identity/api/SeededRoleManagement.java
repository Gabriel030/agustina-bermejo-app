package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.repository.RoleManagesRepository;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public final class SeededRoleManagement {

    private static final Map<String, Set<String>> VISIBLE = Map.of(
            "ADMINISTRATIVO", Set.of("DOCENTE", "PRECEPTOR"),
            "SUBDIRECTOR", Set.of("DOCENTE", "PRECEPTOR"),
            "DIRECTOR", Set.of("DOCENTE", "PRECEPTOR", "ADMINISTRATIVO", "SUBDIRECTOR"));

    private static final Map<String, Set<String>> ASSIGNABLE = Map.of(
            "ADMINISTRATIVO", Set.of("DOCENTE", "PRECEPTOR"),
            "SUBDIRECTOR", Set.of("DOCENTE", "PRECEPTOR"),
            "DIRECTOR", Set.of("DOCENTE", "PRECEPTOR", "ADMINISTRATIVO", "SUBDIRECTOR"));

    private SeededRoleManagement() {
    }

    public static RoleManagementFinder finder() {
        RoleManagesRepository repository = mock(RoleManagesRepository.class);
        when(repository.findManagedRoleNames(anyCollection())).thenAnswer(call -> union(VISIBLE, call.getArgument(0)));
        when(repository.findAssignableRoleNames(anyCollection())).thenAnswer(call -> union(ASSIGNABLE, call.getArgument(0)));
        return new RoleManagementFinder(repository);
    }

    private static Set<String> union(Map<String, Set<String>> byActor, Collection<String> actorNames) {
        return actorNames.stream()
                .flatMap(actorName -> byActor.getOrDefault(actorName, Set.of()).stream())
                .collect(Collectors.toSet());
    }
}

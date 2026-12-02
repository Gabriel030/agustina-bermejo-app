package com.red_escuela.backend.shared.permission;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class RoleInheritance {

    private static final Map<String, Set<String>> INHERITED_ROLES = Map.of(
            "SUBDIRECTOR", Set.of("ADMINISTRATIVO"));

    private RoleInheritance() {
    }

    public static Set<String> inheritedBy(String role) {
        return INHERITED_ROLES.getOrDefault(role, Set.of());
    }

    public static Set<String> inheritors(String role) {
        return INHERITED_ROLES.entrySet().stream()
                .filter(entry -> entry.getValue().contains(role))
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    public static List<String> withoutInheritedRoles(Collection<String> roles) {
        Set<String> inherited = roles.stream()
                .flatMap(role -> inheritedBy(role).stream())
                .collect(Collectors.toSet());
        return roles.stream().filter(role -> !inherited.contains(role)).toList();
    }
}

package com.red_escuela.backend.identity.infrastructure;

import com.red_escuela.backend.identity.entity.Role;

import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;

final class ActiveRoleSelector {

    private static final Comparator<Role> DEFAULT_ORDER = Comparator
            .comparingInt(Role::getDisplayOrder)
            .thenComparing(Role::getName);

    private ActiveRoleSelector() {
    }

    static Optional<String> select(Collection<Role> roles, String requestedRole) {
        return roles.stream()
                .filter(role -> role.getName().equals(requestedRole))
                .findAny()
                .or(() -> roles.stream().min(DEFAULT_ORDER))
                .map(Role::getName);
    }
}

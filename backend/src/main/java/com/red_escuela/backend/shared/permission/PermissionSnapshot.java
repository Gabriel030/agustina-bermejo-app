package com.red_escuela.backend.shared.permission;

import java.util.Map;
import java.util.Set;

public record PermissionSnapshot(Map<String, Set<String>> permissionsByRole) {

    public static final PermissionSnapshot EMPTY = new PermissionSnapshot(Map.of());

    public Set<String> permissionsOf(String role) {
        return permissionsByRole.getOrDefault(role, Set.of());
    }

    public boolean grants(String role, String permission) {
        return permissionsByRole.getOrDefault(role, Set.of()).contains(permission);
    }
}

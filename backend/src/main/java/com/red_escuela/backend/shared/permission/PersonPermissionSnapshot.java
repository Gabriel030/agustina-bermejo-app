package com.red_escuela.backend.shared.permission;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

public record PersonPermissionSnapshot(List<ExtensionGrant> extensions) {

    public static final PersonPermissionSnapshot EMPTY = new PersonPermissionSnapshot(List.of());

    public record ExtensionGrant(String permissionCode, ExtensionEffect effect, LocalDateTime expiresAt) {

        boolean isInForceAt(LocalDateTime moment) {
            return expiresAt == null || expiresAt.isAfter(moment);
        }
    }

    public PersonPermissionSnapshot inForceAt(LocalDateTime moment) {
        List<ExtensionGrant> inForce = extensions.stream()
                .filter(extension -> extension.isInForceAt(moment))
                .toList();
        return new PersonPermissionSnapshot(inForce);
    }

    public boolean allows(String permission, boolean grantedByRole) {
        if (isExtendedWith(ExtensionEffect.REDUCED, permission)) {
            return false;
        }
        return grantedByRole || isExtendedWith(ExtensionEffect.ADDED, permission);
    }

    public Set<String> effectiveOver(Set<String> rolePermissions) {
        Set<String> effective = new TreeSet<>(rolePermissions);
        effective.addAll(codesWith(ExtensionEffect.ADDED));
        effective.removeAll(codesWith(ExtensionEffect.REDUCED));
        return effective;
    }

    private boolean isExtendedWith(ExtensionEffect effect, String permission) {
        return extensions.stream()
                .anyMatch(extension -> extension.effect() == effect && extension.permissionCode().equals(permission));
    }

    private Set<String> codesWith(ExtensionEffect effect) {
        return extensions.stream()
                .filter(extension -> extension.effect() == effect)
                .map(ExtensionGrant::permissionCode)
                .collect(Collectors.toSet());
    }
}

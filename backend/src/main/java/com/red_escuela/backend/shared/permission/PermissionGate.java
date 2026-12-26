package com.red_escuela.backend.shared.permission;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.TreeSet;

@Component("permissionGate")
public class PermissionGate {

    private final PermissionSnapshotCache cache;
    private final PersonPermissionSnapshotCache extensionCache;

    public PermissionGate(PermissionSnapshotCache cache, PersonPermissionSnapshotCache extensionCache) {
        this.cache = cache;
        this.extensionCache = extensionCache;
    }

    public boolean allows(Authentication authentication, String permission) {
        return decide(authentication, permission);
    }

    public boolean allowsWithoutInheritance(Authentication authentication, String permission) {
        return allows(authentication, permission);
    }

    public Set<String> grantedTo(Authentication authentication) {
        if (isNotAuthenticated(authentication)) {
            return Set.of();
        }
        PermissionSnapshot snapshot = cache.current();
        Long personId = personIdOf(authentication);
        Set<String> granted = new TreeSet<>();
        for (String role : AuthenticatedRoles.namesOf(authentication)) {
            PersonPermissionSnapshot extensions = extensionCache.current(personId, role);
            granted.addAll(extensions.effectiveOver(snapshot.permissionsOf(role)));
        }
        return granted;
    }

    private boolean decide(Authentication authentication, String permission) {
        if (isNotAuthenticated(authentication)) {
            return false;
        }
        PermissionSnapshot snapshot = cache.current();
        Long personId = personIdOf(authentication);
        for (String role : AuthenticatedRoles.namesOf(authentication)) {
            PersonPermissionSnapshot extensions = extensionCache.current(personId, role);
            if (extensions.allows(permission, snapshot.grants(role, permission))) {
                return true;
            }
        }
        return false;
    }

    private boolean isNotAuthenticated(Authentication authentication) {
        return authentication == null || !authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken;
    }

    private Long personIdOf(Authentication authentication) {
        try {
            return Long.valueOf(authentication.getName());
        } catch (NumberFormatException notAPerson) {
            return null;
        }
    }
}

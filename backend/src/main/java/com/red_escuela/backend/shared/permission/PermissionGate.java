package com.red_escuela.backend.shared.permission;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Component("permissionGate")
public class PermissionGate {

    private static final String ROLE_PREFIX = "ROLE_";

    private final PermissionSnapshotCache cache;

    public PermissionGate(PermissionSnapshotCache cache) {
        this.cache = cache;
    }

    public boolean allows(Authentication authentication, String permission) {
        return decide(authentication, permission);
    }

    public boolean allowsWithoutInheritance(Authentication authentication, String permission) {
        return allows(authentication, permission);
    }

    public Set<String> grantedTo(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken) {
            return Set.of();
        }
        PermissionSnapshot snapshot = cache.current();
        return AuthenticatedRoles.namesOf(authentication).stream()
                .flatMap(role -> snapshot.permissionsOf(role).stream())
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private boolean decide(Authentication authentication, String permission) {
        if (authentication == null || !authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken) {
            return false;
        }
        PermissionSnapshot snapshot = cache.current();
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String name = authority.getAuthority();
            if (name == null || !name.startsWith(ROLE_PREFIX)) {
                continue;
            }
            String role = name.substring(ROLE_PREFIX.length());
            if (snapshot.grants(role, permission)) {
                return true;
            }
        }
        return false;
    }
}

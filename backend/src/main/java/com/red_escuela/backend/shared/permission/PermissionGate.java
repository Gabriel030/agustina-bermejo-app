package com.red_escuela.backend.shared.permission;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

@Component("permissionGate")
public class PermissionGate {

    private static final String ROLE_PREFIX = "ROLE_";

    private final PermissionSnapshotCache cache;

    public PermissionGate(PermissionSnapshotCache cache) {
        this.cache = cache;
    }

    public boolean allows(Authentication authentication, String permission) {
        return decide(authentication, permission, false);
    }

    public boolean allowsWithoutInheritance(Authentication authentication, String permission) {
        return decide(authentication, permission, true);
    }

    private boolean decide(Authentication authentication, String permission, boolean ignoreInheritedRoles) {
        if (authentication == null || !authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken) {
            return false;
        }
        PermissionSnapshot snapshot = cache.current();
        Set<String> inherited = ignoreInheritedRoles ? inheritedRolesOf(authentication) : Set.of();
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String name = authority.getAuthority();
            if (name == null || !name.startsWith(ROLE_PREFIX)) {
                continue;
            }
            String role = name.substring(ROLE_PREFIX.length());
            if (!inherited.contains(role) && snapshot.grants(role, permission)) {
                return true;
            }
        }
        return false;
    }

    private static Set<String> inheritedRolesOf(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(name -> name != null && name.startsWith(ROLE_PREFIX))
                .flatMap(name -> RoleInheritance.inheritedBy(name.substring(ROLE_PREFIX.length())).stream())
                .collect(Collectors.toUnmodifiableSet());
    }

}

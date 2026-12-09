package com.red_escuela.backend.shared.permission;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.List;

public final class AuthenticatedRoles {

    private static final String ROLE_PREFIX = "ROLE_";

    private AuthenticatedRoles() {
    }

    public static List<String> namesOf(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority != null && authority.startsWith(ROLE_PREFIX))
                .map(authority -> authority.substring(ROLE_PREFIX.length()))
                .toList();
    }

    public static boolean has(Authentication authentication, String role) {
        return namesOf(authentication).contains(role);
    }
}

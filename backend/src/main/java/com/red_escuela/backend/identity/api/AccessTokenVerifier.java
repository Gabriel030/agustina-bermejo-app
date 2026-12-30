package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.infrastructure.AccountAccessStateCache;
import com.red_escuela.backend.identity.repository.AccountAccessState;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class AccessTokenVerifier {
    private final JwtService jwtService;
    private final AccountAccessStateCache accountAccessStateCache;

    public AccessTokenVerifier(JwtService jwtService, AccountAccessStateCache accountAccessStateCache) {
        this.jwtService = jwtService;
        this.accountAccessStateCache = accountAccessStateCache;
    }

    public Optional<AuthenticatedPrincipal> verify(String accessToken) {
        try {
            Claims claims = jwtService.validateAndParse(accessToken);
            List<String> roles = claims.get("roles", List.class);
            Integer claimedTokenVersion = claims.get(JwtService.TOKEN_VERSION_CLAIM, Integer.class);
            int tokenVersion = claimedTokenVersion == null ? 0 : claimedTokenVersion;
            Optional<AccountAccessState> admittedState = accountAccessStateCache.find(Long.parseLong(claims.getSubject()))
                    .filter(state -> state.admits(tokenVersion));
            if (admittedState.isEmpty()) {
                return Optional.empty();
            }
            return activeRoles(roles == null ? List.of() : roles, claims.get(JwtService.ACTIVE_ROLE_CLAIM, String.class))
                    .map(active -> new AuthenticatedPrincipal(claims.getSubject(), active,
                            admittedState.get().mustChangePassword()));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private Optional<List<String>> activeRoles(List<String> heldRoles, String activeRole) {
        if (activeRole == null) {
            return Optional.of(heldRoles).filter(roles -> roles.size() <= 1);
        }
        return Optional.of(List.of(activeRole)).filter(heldRoles::containsAll);
    }
}

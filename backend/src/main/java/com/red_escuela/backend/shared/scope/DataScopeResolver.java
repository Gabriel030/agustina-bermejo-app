package com.red_escuela.backend.shared.scope;

import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataScopeResolver {

    private final PermissionGate permissionGate;
    private final List<DataScopeLinkSource> linkSources;

    public DataScopeResolver(PermissionGate permissionGate, List<DataScopeLinkSource> linkSources) {
        this.permissionGate = permissionGate;
        this.linkSources = List.copyOf(linkSources);
    }

    public boolean hasUnrestrictedAccess(String accessAllPermission) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return permissionGate.allows(authentication, accessAllPermission);
    }

    public DataScope resolveForCurrentUser(String accessAllPermission) {
        return resolve(SecurityContextHolder.getContext().getAuthentication(), accessAllPermission);
    }

    public DataScope ownScopeForCurrentUser() {
        return ownScope(SecurityContextHolder.getContext().getAuthentication());
    }

    public DataScope resolve(Authentication authentication, String accessAllPermission) {
        if (permissionGate.allows(authentication, accessAllPermission)) {
            return DataScope.unrestrictedScope();
        }
        return ownScope(authentication);
    }

    private DataScope ownScope(Authentication authentication) {
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
            return DataScope.limitedTo(DataScopeLinks.none());
        }
        Long personId = Long.valueOf(authentication.getName());
        DataScopeLinks links = linkSources.stream()
                .map(source -> source.linksOf(personId))
                .reduce(DataScopeLinks.none(), DataScopeLinks::union);
        return DataScope.limitedTo(links);
    }
}

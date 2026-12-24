package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.repository.RoleManagesRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Set;

@Component
@Transactional(readOnly = true)
public class RoleManagementFinder {

    private final RoleManagesRepository roleManagesRepository;

    public RoleManagementFinder(RoleManagesRepository roleManagesRepository) {
        this.roleManagesRepository = roleManagesRepository;
    }

    public Set<String> visibleRoleNames(Collection<String> actorRoleNames) {
        if (actorRoleNames.isEmpty()) {
            return Set.of();
        }
        return roleManagesRepository.findManagedRoleNames(actorRoleNames);
    }

    public Set<String> assignableRoleNames(Collection<String> actorRoleNames) {
        if (actorRoleNames.isEmpty()) {
            return Set.of();
        }
        return roleManagesRepository.findAssignableRoleNames(actorRoleNames);
    }

    public boolean canView(Collection<String> actorRoleNames, Collection<String> targetRoleNames) {
        Set<String> visible = visibleRoleNames(actorRoleNames);
        return targetRoleNames.stream().anyMatch(visible::contains);
    }
}

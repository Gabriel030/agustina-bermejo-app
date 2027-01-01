package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.repository.RoleRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class AssignableOwnerRoleFinder {

    private final RoleRepository roleRepository;

    public AssignableOwnerRoleFinder(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public Set<String> findAssignableOwnerRoleNames() {
        return roleRepository.findByAssignableAsOwnerTrue().stream().map(Role::getName).collect(Collectors.toSet());
    }

    public boolean canOwnWithAnyRole(Collection<String> roleNames) {
        Set<String> assignableRoleNames = findAssignableOwnerRoleNames();
        return roleNames.stream().anyMatch(assignableRoleNames::contains);
    }
}

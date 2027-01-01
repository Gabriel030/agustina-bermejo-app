package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.identity.specialist.PlatformAdminProvisioner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class AudienceRoleFinder {

    private final RoleRepository roleRepository;

    public AudienceRoleFinder(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public Set<String> addressableRoleNames() {
        return roleRepository.findAll().stream()
                .map(Role::getName)
                .filter(name -> !PlatformAdminProvisioner.ROLE_NAME.equals(name))
                .collect(Collectors.toSet());
    }
}

package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.permission.AuthenticatedRoles;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component("teachingRoleGate")
@Transactional(readOnly = true)
public class TeachingRoleGate {

    private final RoleRepository roleRepository;

    public TeachingRoleGate(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public boolean allows(Authentication authentication) {
        List<String> roleNames = AuthenticatedRoles.namesOf(authentication);
        return !roleNames.isEmpty() && roleRepository.existsByNameInAndTeachesTrue(roleNames);
    }
}

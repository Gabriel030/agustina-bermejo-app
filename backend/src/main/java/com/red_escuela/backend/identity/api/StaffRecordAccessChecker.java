package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.shared.permission.AuthenticatedRoles;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class StaffRecordAccessChecker {

    private final PersonRepository personRepository;

    private final RoleManagementFinder roleManagementFinder;

    public StaffRecordAccessChecker(PersonRepository personRepository, RoleManagementFinder roleManagementFinder) {
        this.personRepository = personRepository;
        this.roleManagementFinder = roleManagementFinder;
    }

    @Transactional(readOnly = true)
    public void requireCanView(Long staffPersonId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (staffPersonId.equals(Long.valueOf(authentication.getName()))) {
            return;
        }
        List<String> actorRoles = AuthenticatedRoles.namesOf(authentication);
        Person target = personRepository.findAllWithRolesByIdIn(List.of(staffPersonId)).stream()
                .findFirst()
                .orElseThrow(() -> new PersonNotFoundException(staffPersonId));
        List<String> targetRoles = target.getRoles().stream().map(Role::getName).toList();
        if (!roleManagementFinder.canView(actorRoles, targetRoles)) {
            throw new PersonNotFoundException(staffPersonId);
        }
    }
}

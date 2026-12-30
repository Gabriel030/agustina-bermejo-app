package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.api.RoleManagementFinder;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.shared.permission.AuthenticatedRoles;
import org.springframework.security.core.context.SecurityContextHolder;
import com.red_escuela.backend.identity.exception.RoleNotAssignableByActorException;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.List;
import java.util.Optional;

@Service
public class StaffRoleAssignmentPolicy {
    private final EmailChangeRequester emailChangeRequester;

    private final RoleManagementFinder roleManagementFinder;

    public StaffRoleAssignmentPolicy(EmailChangeRequester emailChangeRequester,
                                     RoleManagementFinder roleManagementFinder) {
        this.emailChangeRequester = emailChangeRequester;
        this.roleManagementFinder = roleManagementFinder;
    }

    public void requireNoEmailChangeInFlight(Person target) {
        emailChangeRequester.requireNoEmailChangeInFlight(target);
    }

    public void requireCanAssign(String targetRole) {
        if (targetRole == null) {
            throw new RoleNotAssignableByActorException("desconocido");
        }
        List<String> actorRoleNames = AuthenticatedRoles.namesOf(SecurityContextHolder.getContext().getAuthentication());
        boolean authorized = roleManagementFinder.assignableRoleNames(actorRoleNames).contains(targetRole);
        if (!authorized) {
            throw new RoleNotAssignableByActorException(targetRole);
        }
    }

    public void requireManageableOrNotFound(Long personId, String targetRole) {
        try {
            requireCanAssign(targetRole);
        } catch (RoleNotAssignableByActorException exception) {
            throw new PersonNotFoundException(personId);
        }
    }

    public Set<String> visibleRolesForCurrentActor() {
        List<String> actorRoleNames = AuthenticatedRoles.namesOf(SecurityContextHolder.getContext().getAuthentication());
        return roleManagementFinder.visibleRoleNames(actorRoleNames);
    }

    public String resolveStaffRole(Person person) {
        return findStaffRole(person).map(Role::getName).orElse(null);
    }

    public Optional<Role> findStaffRole(Person person) {
        return person.getRoles().stream()
                .filter(Role::isAssignableStaff)
                .findFirst();
    }
}

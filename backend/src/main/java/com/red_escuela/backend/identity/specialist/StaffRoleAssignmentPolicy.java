package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.api.RoleManagementFinder;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.RoleNotAssignableByActorException;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.List;

@Service
public class StaffRoleAssignmentPolicy {
    public static final Set<String> STAFF_ROLES = Set.of("DOCENTE", "PRECEPTOR", "ADMINISTRATIVO", "SUBDIRECTOR");

    private final CurrentPersonService currentPersonService;

    private final EmailChangeRequester emailChangeRequester;

    private final RoleManagementFinder roleManagementFinder;

    public StaffRoleAssignmentPolicy(CurrentPersonService currentPersonService, EmailChangeRequester emailChangeRequester,
                                     RoleManagementFinder roleManagementFinder) {
        this.currentPersonService = currentPersonService;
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
        Person actor = currentPersonService.resolveCurrentPerson();
        List<String> actorRoleNames = actor.getRoles().stream().map(Role::getName).toList();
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
        Person actor = currentPersonService.resolveCurrentPerson();
        List<String> actorRoleNames = actor.getRoles().stream().map(Role::getName).toList();
        return roleManagementFinder.visibleRoleNames(actorRoleNames);
    }

    public String resolveStaffRole(Person person) {
        return person.getRoles().stream()
                .map(Role::getName)
                .filter(STAFF_ROLES::contains)
                .findFirst()
                .orElse(null);
    }
}

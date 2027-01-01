package com.red_escuela.backend.identity.service;

import java.util.List;
import java.util.Comparator;
import com.red_escuela.backend.identity.dto.ChangeStaffRoleRequest;
import com.red_escuela.backend.identity.specialist.PersonPermissionArchiver;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.DirectorRoleNotChangeableException;
import com.red_escuela.backend.identity.exception.InvalidStaffRoleException;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.exception.StaffHasActiveTeachingAssignmentsException;
import com.red_escuela.backend.identity.exception.StaffRoleUnchangedException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.identity.specialist.IdentityAuditRecorder;
import com.red_escuela.backend.identity.specialist.RoleGrantCeilingPolicy;
import com.red_escuela.backend.identity.specialist.SessionRevoker;
import com.red_escuela.backend.identity.specialist.StaffInstructorProfileCreator;
import com.red_escuela.backend.identity.specialist.StaffRoleAssignmentPolicy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChangeStaffRoleTransaction {
    private static final String DIRECTOR_ROLE = "DIRECTOR";

    private final PersonPermissionArchiver personPermissionArchiver;
    private final PersonRepository personRepository;
    private final RoleGrantCeilingPolicy roleGrantCeilingPolicy;
    private final RoleRepository roleRepository;
    private final StaffRoleAssignmentPolicy staffRoleAssignmentPolicy;
    private final SessionRevoker sessionRevoker;
    private final IdentityAuditRecorder identityAuditRecorder;
    private final StaffInstructorProfileCreator staffInstructorProfileCreator;
    private final StaffTeachingAssignmentsReader staffTeachingAssignmentsReader;

    public ChangeStaffRoleTransaction(PersonRepository personRepository, RoleRepository roleRepository,
                                      StaffRoleAssignmentPolicy staffRoleAssignmentPolicy,
                                      SessionRevoker sessionRevoker, IdentityAuditRecorder identityAuditRecorder,
                                      StaffInstructorProfileCreator staffInstructorProfileCreator,
                                      StaffTeachingAssignmentsReader staffTeachingAssignmentsReader,
            PersonPermissionArchiver personPermissionArchiver,
            RoleGrantCeilingPolicy roleGrantCeilingPolicy) {
        this.roleGrantCeilingPolicy = roleGrantCeilingPolicy;
        this.personPermissionArchiver = personPermissionArchiver;
        this.staffTeachingAssignmentsReader = staffTeachingAssignmentsReader;
        this.staffInstructorProfileCreator = staffInstructorProfileCreator;
        this.personRepository = personRepository;
        this.roleRepository = roleRepository;
        this.staffRoleAssignmentPolicy = staffRoleAssignmentPolicy;
        this.sessionRevoker = sessionRevoker;
        this.identityAuditRecorder = identityAuditRecorder;
    }

    @Transactional
    public UpdatedStaff changeRole(Long personId, ChangeStaffRoleRequest request) {
        Person person = personRepository.findByIdForUpdate(personId)
                .orElseThrow(() -> new PersonNotFoundException(personId));
        requireNotDirector(person);
        List<Role> previous = staffRoleAssignmentPolicy.findStaffRoles(person);
        if (previous.isEmpty()) {
            throw new PersonNotFoundException(personId);
        }
        List<Role> requested = request.roles().stream()
                .distinct()
                .map(this::requireStaffRole)
                .sorted(Comparator.comparingInt(Role::getDisplayOrder))
                .toList();
        List<String> previousNames = previous.stream().map(Role::getName).toList();
        List<String> requestedNames = requested.stream().map(Role::getName).toList();
        List<Role> added = requested.stream().filter(role -> !previousNames.contains(role.getName())).toList();
        List<Role> removed = previous.stream().filter(role -> !requestedNames.contains(role.getName())).toList();
        if (added.isEmpty() && removed.isEmpty()) {
            throw new StaffRoleUnchangedException(String.join(", ", requestedNames));
        }
        roleGrantCeilingPolicy.requireRoleAssignmentPermission(String.join(", ", requestedNames));
        added.forEach(role -> staffRoleAssignmentPolicy.requireManagedRole(role.getName()));
        added.forEach(roleGrantCeilingPolicy::requireWithinActorPermissions);
        removed.forEach(role -> staffRoleAssignmentPolicy.requireManagedRole(role.getName()));
        requireNoActiveTeachingAssignments(person, previous, requested);
        List<String> removedNames = removed.stream().map(Role::getName).toList();
        person.getRoles().removeIf(current -> removedNames.contains(current.getName()));
        person.getRoles().addAll(added);
        personRepository.save(person);
        personPermissionArchiver.archiveForRoles(personId, removed.stream().map(Role::getId).toList(),
                "Se quitó el rol a la persona");
        if (added.stream().anyMatch(Role::isTeaches)) {
            staffInstructorProfileCreator.createInstructorProfileFor(person);
        }
        sessionRevoker.revokeAllSessions(person);
        identityAuditRecorder.recordStaffRoleChanged(person, String.join(", ", previousNames),
                String.join(", ", requestedNames), request.reason());
        return new UpdatedStaff(person, requestedNames);
    }

    private Role requireStaffRole(String name) {
        return roleRepository.findByName(name)
                .filter(Role::isAssignableStaff)
                .orElseThrow(() -> new InvalidStaffRoleException(name));
    }

    private void requireNoActiveTeachingAssignments(Person person, List<Role> previous, List<Role> requested) {
        if (previous.stream().noneMatch(Role::isTeaches) || requested.stream().anyMatch(Role::isTeaches)) {
            return;
        }
        int assignmentCount = staffTeachingAssignmentsReader.readActiveAssignments(person.getId()).size();
        if (assignmentCount > 0) {
            throw new StaffHasActiveTeachingAssignmentsException(assignmentCount);
        }
    }

    private void requireNotDirector(Person person) {
        boolean isDirector = person.getRoles().stream().anyMatch(role -> DIRECTOR_ROLE.equals(role.getName()));
        if (isDirector) {
            throw new DirectorRoleNotChangeableException();
        }
    }
}

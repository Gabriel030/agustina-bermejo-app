package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.dto.ChangeStaffRoleRequest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.DirectorRoleNotChangeableException;
import com.red_escuela.backend.identity.exception.InvalidStaffRoleException;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.exception.RoleNotFoundException;
import com.red_escuela.backend.identity.exception.StaffHasActiveTeachingAssignmentsException;
import com.red_escuela.backend.identity.exception.StaffRoleUnchangedException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.identity.specialist.IdentityAuditRecorder;
import com.red_escuela.backend.identity.specialist.SessionRevoker;
import com.red_escuela.backend.identity.specialist.StaffInstructorProfileCreator;
import com.red_escuela.backend.identity.specialist.StaffRoleAssignmentPolicy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChangeStaffRoleTransaction {
    private static final String DIRECTOR_ROLE = "DIRECTOR";
    private static final String TEACHER_ROLE = "DOCENTE";

    private final PersonRepository personRepository;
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
                                      StaffTeachingAssignmentsReader staffTeachingAssignmentsReader) {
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
        String previousRole = staffRoleAssignmentPolicy.resolveStaffRole(person);
        if (previousRole == null) {
            throw new PersonNotFoundException(personId);
        }
        String newRole = request.role();
        if (!StaffRoleAssignmentPolicy.STAFF_ROLES.contains(newRole)) {
            throw new InvalidStaffRoleException(newRole);
        }
        if (previousRole.equals(newRole)) {
            throw new StaffRoleUnchangedException(newRole);
        }
        requireNoActiveTeachingAssignments(person, previousRole);
        Role role = roleRepository.findByName(newRole)
                .orElseThrow(() -> new RoleNotFoundException(newRole));
        person.getRoles().removeIf(current -> previousRole.equals(current.getName()));
        person.getRoles().add(role);
        personRepository.save(person);
        if ("DOCENTE".equals(newRole)) {
            staffInstructorProfileCreator.createInstructorProfileFor(person);
        }
        sessionRevoker.revokeAllSessions(person);
        identityAuditRecorder.recordStaffRoleChanged(person, previousRole, newRole, request.reason());
        return new UpdatedStaff(person, newRole);
    }

    private void requireNoActiveTeachingAssignments(Person person, String previousRole) {
        if (!TEACHER_ROLE.equals(previousRole)) {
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

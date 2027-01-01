package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.api.StaffRecordAccessChecker;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.exception.PersonPermissionRoleNotAssignedException;
import com.red_escuela.backend.identity.exception.PersonPermissionRoleNotExtendableException;
import com.red_escuela.backend.identity.exception.PersonPermissionSelfChangeException;
import com.red_escuela.backend.identity.exception.UnknownPermissionRoleException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class PersonPermissionTargetResolver {

    private static final String TOP_ROLE = "DIRECTOR";

    private final PersonRepository personRepository;
    private final RoleRepository roleRepository;
    private final StaffRecordAccessChecker staffRecordAccessChecker;
    private final StaffRoleAssignmentPolicy staffRoleAssignmentPolicy;

    public PersonPermissionTargetResolver(PersonRepository personRepository, RoleRepository roleRepository,
                                          StaffRecordAccessChecker staffRecordAccessChecker,
                                          StaffRoleAssignmentPolicy staffRoleAssignmentPolicy) {
        this.personRepository = personRepository;
        this.roleRepository = roleRepository;
        this.staffRecordAccessChecker = staffRecordAccessChecker;
        this.staffRoleAssignmentPolicy = staffRoleAssignmentPolicy;
    }

    public Person findVisiblePerson(Long personId) {
        staffRecordAccessChecker.requireCanView(personId);
        return personRepository.findById(personId).orElseThrow(() -> new PersonNotFoundException(personId));
    }

    public Person lockEditablePerson(Long personId) {
        staffRecordAccessChecker.requireCanView(personId);
        if (personId.equals(currentActorId())) {
            throw new PersonPermissionSelfChangeException();
        }
        return personRepository.findByIdForUpdate(personId).orElseThrow(() -> new PersonNotFoundException(personId));
    }

    public Role findHeldRole(Person person, String roleName) {
        Role role = roleRepository.findByName(roleName).orElseThrow(() -> new UnknownPermissionRoleException(roleName));
        if (person.getRoles().stream().noneMatch(held -> held.getName().equals(role.getName()))) {
            throw new PersonPermissionRoleNotAssignedException(roleName);
        }
        return role;
    }

    public Role findEditableRole(Person person, String roleName) {
        Role role = roleRepository.findByName(roleName).orElseThrow(() -> new UnknownPermissionRoleException(roleName));
        if (TOP_ROLE.equals(role.getName()) || !role.isAssignableStaff()) {
            throw new PersonPermissionRoleNotExtendableException(roleName);
        }
        staffRoleAssignmentPolicy.requireManagedRole(role.getName());
        return findHeldRole(person, roleName);
    }

    public Long currentActorId() {
        return Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}

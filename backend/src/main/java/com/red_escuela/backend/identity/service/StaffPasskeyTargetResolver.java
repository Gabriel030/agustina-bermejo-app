package com.red_escuela.backend.identity.service;

import java.util.List;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.specialist.PasskeySettings;
import com.red_escuela.backend.identity.specialist.StaffRoleAssignmentPolicy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffPasskeyTargetResolver {
    private final PasskeySettings passkeySettings;
    private final PersonRepository personRepository;
    private final StaffRoleAssignmentPolicy staffRoleAssignmentPolicy;

    public StaffPasskeyTargetResolver(PasskeySettings passkeySettings, PersonRepository personRepository,
                                      StaffRoleAssignmentPolicy staffRoleAssignmentPolicy) {
        this.passkeySettings = passkeySettings;
        this.personRepository = personRepository;
        this.staffRoleAssignmentPolicy = staffRoleAssignmentPolicy;
    }

    @Transactional(readOnly = true)
    public Long resolveManageablePersonId(Long staffId) {
        passkeySettings.requireEnabled();
        Person person = personRepository.findById(staffId).orElseThrow(() -> new PersonNotFoundException(staffId));
        List<String> staffRoles = staffRoleAssignmentPolicy.resolveStaffRoles(person);
        if (staffRoles.isEmpty()) {
            throw new PersonNotFoundException(staffId);
        }
        staffRoleAssignmentPolicy.requireCanAssignAll(staffRoles);
        return person.getId();
    }
}

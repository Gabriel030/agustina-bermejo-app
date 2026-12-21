package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.identity.dto.PersonPasskeyListResponse;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.service.PersonPasskeysAdminReader;
import com.red_escuela.backend.identity.specialist.PasskeySettings;
import com.red_escuela.backend.identity.specialist.StaffRoleAssignmentPolicy;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListStaffPasskeysService implements ListStaffPasskeysUseCase {
    private final PasskeySettings passkeySettings;
    private final PersonRepository personRepository;
    private final StaffRoleAssignmentPolicy staffRoleAssignmentPolicy;
    private final PersonPasskeysAdminReader personPasskeysAdminReader;

    public ListStaffPasskeysService(PasskeySettings passkeySettings, PersonRepository personRepository,
                                    StaffRoleAssignmentPolicy staffRoleAssignmentPolicy,
                                    PersonPasskeysAdminReader personPasskeysAdminReader) {
        this.passkeySettings = passkeySettings;
        this.personRepository = personRepository;
        this.staffRoleAssignmentPolicy = staffRoleAssignmentPolicy;
        this.personPasskeysAdminReader = personPasskeysAdminReader;
    }

    @Override
    public PersonPasskeyListResponse listPasskeys(Long staffId) {
        passkeySettings.requireEnabled();
        Person person = personRepository.findById(staffId).orElseThrow(() -> new PersonNotFoundException(staffId));
        String staffRole = staffRoleAssignmentPolicy.resolveStaffRole(person);
        if (staffRole == null) {
            throw new PersonNotFoundException(staffId);
        }
        staffRoleAssignmentPolicy.requireCanAssign(staffRole);
        return personPasskeysAdminReader.read(staffId);
    }
}

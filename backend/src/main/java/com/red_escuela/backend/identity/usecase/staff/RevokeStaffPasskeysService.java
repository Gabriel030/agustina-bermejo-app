package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.service.PasskeysAdminRevocationTransaction;
import com.red_escuela.backend.identity.specialist.PasskeySettings;
import com.red_escuela.backend.identity.specialist.StaffRoleAssignmentPolicy;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RevokeStaffPasskeysService implements RevokeStaffPasskeysUseCase {
    private final PasskeySettings passkeySettings;
    private final PersonRepository personRepository;
    private final StaffRoleAssignmentPolicy staffRoleAssignmentPolicy;
    private final CurrentActorFinder currentActorFinder;
    private final PasskeysAdminRevocationTransaction passkeysAdminRevocationTransaction;

    public RevokeStaffPasskeysService(PasskeySettings passkeySettings, PersonRepository personRepository,
                                      StaffRoleAssignmentPolicy staffRoleAssignmentPolicy, CurrentActorFinder currentActorFinder,
                                      PasskeysAdminRevocationTransaction passkeysAdminRevocationTransaction) {
        this.passkeySettings = passkeySettings;
        this.personRepository = personRepository;
        this.staffRoleAssignmentPolicy = staffRoleAssignmentPolicy;
        this.currentActorFinder = currentActorFinder;
        this.passkeysAdminRevocationTransaction = passkeysAdminRevocationTransaction;
    }

    @Override
    public void revokePasskeys(Long staffId, String reason) {
        passkeySettings.requireEnabled();
        Person person = personRepository.findById(staffId).orElseThrow(() -> new PersonNotFoundException(staffId));
        String staffRole = staffRoleAssignmentPolicy.resolveStaffRole(person);
        if (staffRole == null) {
            throw new PersonNotFoundException(staffId);
        }
        staffRoleAssignmentPolicy.requireCanAssign(staffRole);
        passkeysAdminRevocationTransaction.revokeAll(staffId, currentActorFinder.currentPersonId(), reason);
    }
}

package com.red_escuela.backend.identity.usecase.staff;

import java.util.List;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.specialist.StaffRoleAssignmentPolicy;
import com.red_escuela.backend.identity.service.TemporaryCredentialsReissuer;
import com.red_escuela.backend.shared.UseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@UseCase
public class ResetStaffPasswordService implements ResetStaffPasswordUseCase {

    private static final Logger log = LoggerFactory.getLogger(ResetStaffPasswordService.class);

    private final PersonRepository personRepository;
    private final StaffRoleAssignmentPolicy staffRoleAssignmentPolicy;
    private final TemporaryCredentialsReissuer temporaryCredentialsReissuer;

    public ResetStaffPasswordService(PersonRepository personRepository,
                                     StaffRoleAssignmentPolicy staffRoleAssignmentPolicy,
                                     TemporaryCredentialsReissuer temporaryCredentialsReissuer) {
        this.personRepository = personRepository;
        this.staffRoleAssignmentPolicy = staffRoleAssignmentPolicy;
        this.temporaryCredentialsReissuer = temporaryCredentialsReissuer;
    }

    @Override
    public void resetPassword(Long personId) {
        Person person = personRepository.findById(personId)
                .orElseThrow(() -> new PersonNotFoundException(personId));
        List<String> staffRoles = staffRoleAssignmentPolicy.resolveStaffRoles(person);
        if (staffRoles.isEmpty()) {
            throw new PersonNotFoundException(personId);
        }
        staffRoleAssignmentPolicy.requireCanAssignAll(staffRoles);
        staffRoleAssignmentPolicy.requireNoEmailChangeInFlight(person);
        temporaryCredentialsReissuer.reissue(personId);
        log.info("Contraseña temporal emitida por reset: personId={}", personId);
    }
}

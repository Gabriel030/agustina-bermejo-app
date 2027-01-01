package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.api.TemporaryCredentialsIssuer;
import com.red_escuela.backend.identity.dto.CreateStaffRequest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.DniAlreadyExistsException;
import com.red_escuela.backend.identity.exception.EmailAlreadyExistsException;
import com.red_escuela.backend.identity.exception.InvalidStaffRoleException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.identity.specialist.IdentityAuditRecorder;
import com.red_escuela.backend.identity.specialist.RoleGrantCeilingPolicy;
import com.red_escuela.backend.identity.specialist.PersonFactory;
import com.red_escuela.backend.identity.specialist.StaffInstructorProfileCreator;
import com.red_escuela.backend.identity.specialist.StaffRoleAssignmentPolicy;
import com.red_escuela.backend.shared.domain.EmailAddress;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateStaffTransaction {
    private final PersonRepository personRepository;
    private final StaffInstructorProfileCreator staffInstructorProfileCreator;
    private final RoleRepository roleRepository;
    private final PersonFactory personFactory;
    private final StaffRoleAssignmentPolicy staffRoleAssignmentPolicy;
    private final TemporaryCredentialsIssuer temporaryCredentialsIssuer;
    private final IdentityAuditRecorder identityAuditRecorder;
    private final RoleGrantCeilingPolicy roleGrantCeilingPolicy;

    public CreateStaffTransaction(PersonRepository personRepository, StaffInstructorProfileCreator staffInstructorProfileCreator,
                                  RoleRepository roleRepository, PersonFactory personFactory,
                                  StaffRoleAssignmentPolicy staffRoleAssignmentPolicy,
                                  TemporaryCredentialsIssuer temporaryCredentialsIssuer,
                                  IdentityAuditRecorder identityAuditRecorder,
                                  RoleGrantCeilingPolicy roleGrantCeilingPolicy) {
        this.roleGrantCeilingPolicy = roleGrantCeilingPolicy;
        this.personRepository = personRepository;
        this.staffInstructorProfileCreator = staffInstructorProfileCreator;
        this.roleRepository = roleRepository;
        this.personFactory = personFactory;
        this.staffRoleAssignmentPolicy = staffRoleAssignmentPolicy;
        this.temporaryCredentialsIssuer = temporaryCredentialsIssuer;
        this.identityAuditRecorder = identityAuditRecorder;
    }

    @Transactional
    public Person create(CreateStaffRequest request) {
        String requestedRole = request.role();
        Role role = roleRepository.findByName(requestedRole)
                .filter(Role::isAssignableStaff)
                .orElseThrow(() -> new InvalidStaffRoleException(requestedRole));
        staffRoleAssignmentPolicy.requireCanAssign(requestedRole);
        roleGrantCeilingPolicy.requireWithinActorPermissions(role);
        if (personRepository.findByEmail(EmailAddress.of(request.email())).isPresent()) {
            throw new EmailAlreadyExistsException(request.email());
        }

        Person person = personFactory.createBasePerson(request.nombre(), request.apellido(), request.email());
        person.changeDocument(request.documentType(), request.dni());
        person.setUsername(person.getDni());

        var address = person.getAddress();
        address.setStreet(request.street());
        address.setNumber(request.number());
        address.setFloor(request.floor());
        address.setCity(request.city());
        address.setState(request.state());
        address.setPostalCode(request.postalCode());
        address.setCountry(request.country());

        person.getRoles().add(role);

        try {
            personRepository.saveAndFlush(person);
        } catch (DataIntegrityViolationException e) {
            throw new DniAlreadyExistsException(person.getDocumentType(), person.getDni());
        }

        if (role.isTeaches()) {
            staffInstructorProfileCreator.createInstructorProfileFor(person);
        }

        temporaryCredentialsIssuer.issueTemporaryCredentials(person.getId());

        identityAuditRecorder.recordStaffCreated(person, requestedRole);

        return person;
    }
}

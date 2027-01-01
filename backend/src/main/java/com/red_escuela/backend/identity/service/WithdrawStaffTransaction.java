package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.events.OrphanedPreceptorAssignment;
import com.red_escuela.backend.identity.api.PreceptorCoverageFinder;
import com.red_escuela.backend.identity.specialist.PersonPermissionArchiver;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.events.PreceptorWithdrawnEvent;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.specialist.SessionRevoker;
import com.red_escuela.backend.identity.specialist.StaffRoleAssignmentPolicy;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.domain.StatusType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WithdrawStaffTransaction {

    private static final Logger log = LoggerFactory.getLogger(WithdrawStaffTransaction.class);

    private final PersonPermissionArchiver personPermissionArchiver;
    private final PersonRepository personRepository;
    private final StaffRoleAssignmentPolicy staffRoleAssignmentPolicy;
    private final SessionRevoker sessionRevoker;
    private final AuditTrail auditTrail;
    private final PreceptorCoverageFinder preceptorCoverageFinder;
    private final ApplicationEventPublisher eventPublisher;

    public WithdrawStaffTransaction(PersonRepository personRepository,
                                    StaffRoleAssignmentPolicy staffRoleAssignmentPolicy,
                                    SessionRevoker sessionRevoker,
                                    AuditTrail auditTrail,
                                    PreceptorCoverageFinder preceptorCoverageFinder,
                                    ApplicationEventPublisher eventPublisher,
            PersonPermissionArchiver personPermissionArchiver) {
        this.personPermissionArchiver = personPermissionArchiver;
        this.personRepository = personRepository;
        this.staffRoleAssignmentPolicy = staffRoleAssignmentPolicy;
        this.sessionRevoker = sessionRevoker;
        this.auditTrail = auditTrail;
        this.preceptorCoverageFinder = preceptorCoverageFinder;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void withdraw(Long personId) {
        Person person = personRepository.findByIdForUpdate(personId)
                .orElseThrow(() -> new PersonNotFoundException(personId));
        List<String> staffRoles = staffRoleAssignmentPolicy.resolveStaffRoles(person);
        if (staffRoles.isEmpty()) {
            throw new PersonNotFoundException(personId);
        }
        staffRoleAssignmentPolicy.requireManageableOrNotFound(personId, staffRoles);
        boolean wasActive = person.getStatus() == StatusType.ACTIVE;
        person.setStatus(StatusType.INACTIVE);
        personRepository.save(person);
        personPermissionArchiver.archiveAll(personId, "Baja de la persona");
        sessionRevoker.revokeAllSessions(person);
        auditTrail.record(new AuditRecord(AuditAction.STAFF_WITHDRAWN, AuditEntityType.PERSON, personId,
                null, StatusType.INACTIVE.name(), null));
        if (wasActive) {
            publishPreceptorWithdrawnWhenAssignmentsRemain(person);
        }
        log.info("Personal dado de baja: personId={}, roles={}", personId, staffRoles);
    }

    private void publishPreceptorWithdrawnWhenAssignmentsRemain(Person person) {
        List<OrphanedPreceptorAssignment> orphaned = preceptorCoverageFinder.orphanedAssignmentsOf(person.getId());
        if (!orphaned.isEmpty()) {
            eventPublisher.publishEvent(PreceptorWithdrawnEvent.of(person.getId(),
                    person.getName() + " " + person.getLastname(), orphaned));
        }
    }
}

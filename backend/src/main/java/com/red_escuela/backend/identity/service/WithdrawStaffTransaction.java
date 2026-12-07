package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.events.OrphanedPreceptorAssignment;
import com.red_escuela.backend.identity.api.PreceptorCoverageFinder;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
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
                                    ApplicationEventPublisher eventPublisher) {
        this.personRepository = personRepository;
        this.staffRoleAssignmentPolicy = staffRoleAssignmentPolicy;
        this.sessionRevoker = sessionRevoker;
        this.auditTrail = auditTrail;
        this.preceptorCoverageFinder = preceptorCoverageFinder;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void withdraw(Long personId) {
        Person person = personRepository.findById(personId)
                .orElseThrow(() -> new PersonNotFoundException(personId));
        String staffRole = staffRole(person);
        staffRoleAssignmentPolicy.requireManageableOrNotFound(personId, staffRole);
        boolean wasActive = person.getStatus() == StatusType.ACTIVE;
        person.setStatus(StatusType.INACTIVE);
        personRepository.save(person);
        sessionRevoker.revokeAllSessions(person);
        auditTrail.record(new AuditRecord(AuditAction.STAFF_WITHDRAWN, AuditEntityType.PERSON, personId,
                null, StatusType.INACTIVE.name(), null));
        if (wasActive) {
            publishPreceptorWithdrawnWhenAssignmentsRemain(person);
        }
        log.info("Personal dado de baja: personId={}, role={}", personId, staffRole);
    }

    private void publishPreceptorWithdrawnWhenAssignmentsRemain(Person person) {
        List<OrphanedPreceptorAssignment> orphaned = preceptorCoverageFinder.orphanedAssignmentsOf(person.getId());
        if (!orphaned.isEmpty()) {
            eventPublisher.publishEvent(PreceptorWithdrawnEvent.of(person.getId(),
                    person.getName() + " " + person.getLastname(), orphaned));
        }
    }

    private String staffRole(Person person) {
        return person.getRoles().stream()
                .map(Role::getName)
                .filter(StaffRoleAssignmentPolicy.STAFF_ROLES::contains)
                .findFirst()
                .orElseThrow(() -> new PersonNotFoundException(person.getId()));
    }
}

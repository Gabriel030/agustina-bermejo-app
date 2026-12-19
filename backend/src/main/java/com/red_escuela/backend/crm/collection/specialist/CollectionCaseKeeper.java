package com.red_escuela.backend.crm.collection.specialist;

import com.red_escuela.backend.crm.collection.entity.CollectionCase;
import com.red_escuela.backend.crm.collection.exception.CollectionAssigneeNotEligibleException;
import com.red_escuela.backend.crm.collection.exception.CollectionCaseAlreadyAssignedException;
import com.red_escuela.backend.crm.collection.exception.CollectionCaseStaleException;
import com.red_escuela.backend.crm.collection.repository.CollectionCaseRepository;
import com.red_escuela.backend.identity.api.PersonRoleNamesFinder;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Component
public class CollectionCaseKeeper {

    private static final Set<String> ELIGIBLE_ROLES = Set.of("PRECEPTOR", "ADMINISTRATIVO", "SUBDIRECTOR", "DIRECTOR");

    private final CollectionCaseRepository caseRepository;
    private final StudentFinder studentFinder;
    private final CurrentPersonService currentPersonService;
    private final PersonRoleNamesFinder personRoleNamesFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public CollectionCaseKeeper(CollectionCaseRepository caseRepository, StudentFinder studentFinder,
                                CurrentPersonService currentPersonService, PersonRoleNamesFinder personRoleNamesFinder,
                                AuditTrail auditTrail, Clock clock) {
        this.caseRepository = caseRepository;
        this.studentFinder = studentFinder;
        this.currentPersonService = currentPersonService;
        this.personRoleNamesFinder = personRoleNamesFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public CollectionCase obtain(Long studentId) {
        studentFinder.requireByIdForUpdate(studentId);
        return caseRepository.findByStudentId(studentId).orElseGet(() -> open(studentId));
    }

    @Transactional
    public CollectionCase take(Long studentId) {
        CollectionCase collectionCase = obtain(studentId);
        if (collectionCase.isAssigned()) {
            throw new CollectionCaseAlreadyAssignedException();
        }
        String before = collectionCase.auditSnapshot();
        collectionCase.assignTo(currentPersonService.resolveCurrentPerson().getId(), LocalDateTime.now(clock));
        CollectionCase saved = save(collectionCase);
        auditTrail.record(new AuditRecord(AuditAction.COLLECTION_CASE_TAKEN, AuditEntityType.COLLECTION_CASE, saved.getId(),
                before, saved.auditSnapshot(), null));
        return saved;
    }

    @Transactional
    public CollectionCase reassign(Long studentId, Long assigneePersonId, long version) {
        CollectionCase collectionCase = obtain(studentId);
        if (collectionCase.getVersion() != version) {
            throw new CollectionCaseStaleException();
        }
        requireEligible(assigneePersonId);
        String before = collectionCase.auditSnapshot();
        collectionCase.assignTo(assigneePersonId, LocalDateTime.now(clock));
        CollectionCase saved = save(collectionCase);
        auditTrail.record(new AuditRecord(AuditAction.COLLECTION_CASE_REASSIGNED, AuditEntityType.COLLECTION_CASE,
                saved.getId(), before, saved.auditSnapshot(), null));
        return saved;
    }

    public void requireEligible(Long personId) {
        List<String> roleNames = personRoleNamesFinder.findRoleNamesByPersonId(List.of(personId)).getOrDefault(personId, List.of());
        if (roleNames.stream().noneMatch(ELIGIBLE_ROLES::contains)) {
            throw new CollectionAssigneeNotEligibleException();
        }
    }

    private CollectionCase open(Long studentId) {
        return caseRepository.saveAndFlush(CollectionCase.open(studentId, LocalDateTime.now(clock)));
    }

    private CollectionCase save(CollectionCase collectionCase) {
        try {
            return caseRepository.saveAndFlush(collectionCase);
        } catch (ObjectOptimisticLockingFailureException stale) {
            throw new CollectionCaseStaleException();
        }
    }
}

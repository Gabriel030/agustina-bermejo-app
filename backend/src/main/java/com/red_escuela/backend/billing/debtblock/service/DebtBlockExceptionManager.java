package com.red_escuela.backend.billing.debtblock.service;

import com.red_escuela.backend.billing.debtblock.domain.DebtBlockException;
import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionResponse;
import com.red_escuela.backend.billing.debtblock.dto.GrantDebtBlockExceptionRequest;
import com.red_escuela.backend.billing.debtblock.dto.RevokeDebtBlockExceptionRequest;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionAlreadyActiveException;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionAlreadyRevokedException;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionNotFoundException;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockStudentNotFoundException;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockExceptionRepository;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockStudentLookup;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class DebtBlockExceptionManager {

    private final DebtBlockExceptionRepository repository;
    private final DebtBlockStudentLookup studentLookup;
    private final CurrentActorFinder currentActorFinder;
    private final PersonNameFinder personNames;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public DebtBlockExceptionManager(DebtBlockExceptionRepository repository, DebtBlockStudentLookup studentLookup, CurrentActorFinder currentActorFinder,
                                     PersonNameFinder personNames, AuditTrail auditTrail, Clock clock) {
        this.repository = repository;
        this.studentLookup = studentLookup;
        this.currentActorFinder = currentActorFinder;
        this.personNames = personNames;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public DebtBlockExceptionResponse grant(Long studentId, GrantDebtBlockExceptionRequest request) {
        if (!studentLookup.exists(studentId)) {
            throw new DebtBlockStudentNotFoundException(studentId);
        }
        if (repository.existsByStudentIdAndContextAndRevokedAtIsNull(studentId, request.context())) {
            throw new DebtBlockExceptionAlreadyActiveException(studentId);
        }
        DebtBlockException saved = repository.saveAndFlush(DebtBlockException.grant(studentId, request.context(), request.reason().trim(),
                LocalDateTime.now(clock), currentActorFinder.currentPersonId()));
        auditTrail.record(new AuditRecord(AuditAction.DEBT_BLOCK_EXCEPTION_GRANTED, AuditEntityType.DEBT_BLOCK_EXCEPTION, saved.getId(), null,
                "{\"studentId\":" + studentId + ",\"context\":\"" + request.context() + "\"}", saved.getReason()));
        return toResponses(List.of(saved)).get(0);
    }

    @Transactional
    public DebtBlockExceptionResponse revoke(Long id, RevokeDebtBlockExceptionRequest request) {
        DebtBlockException exception = repository.findById(id).orElseThrow(() -> new DebtBlockExceptionNotFoundException(id));
        if (!exception.isActive()) {
            throw new DebtBlockExceptionAlreadyRevokedException(id);
        }
        exception.revoke(request.reason().trim(), LocalDateTime.now(clock), currentActorFinder.currentPersonId());
        DebtBlockException saved = repository.saveAndFlush(exception);
        auditTrail.record(new AuditRecord(AuditAction.DEBT_BLOCK_EXCEPTION_REVOKED, AuditEntityType.DEBT_BLOCK_EXCEPTION, id,
                "{\"studentId\":" + saved.getStudentId() + ",\"context\":\"" + saved.getContext() + "\"}", null, saved.getRevokeReason()));
        return toResponses(List.of(saved)).get(0);
    }

    @Transactional(readOnly = true)
    public List<DebtBlockExceptionResponse> list(Long studentId) {
        return toResponses(repository.findByStudentIdOrderByGrantedAtDescIdDesc(studentId));
    }

    private List<DebtBlockExceptionResponse> toResponses(List<DebtBlockException> exceptions) {
        Set<Long> personIds = new HashSet<>();
        for (DebtBlockException exception : exceptions) {
            personIds.add(exception.getGrantedById());
            personIds.add(exception.getRevokedById());
        }
        personIds.remove(null);
        Map<Long, String> names = personNames.findFullNamesByPersonId(personIds);
        return exceptions.stream().map(exception -> DebtBlockExceptionResponse.from(exception, names)).toList();
    }
}

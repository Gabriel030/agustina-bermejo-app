package com.red_escuela.backend.billing.debtblock.service;

import com.red_escuela.backend.academicstructure.api.TermPeriodFinder;
import com.red_escuela.backend.academicstructure.api.TermPeriodView;
import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import com.red_escuela.backend.billing.debtblock.domain.DebtBlockException;
import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionResponse;
import com.red_escuela.backend.billing.debtblock.dto.RevokeDebtBlockExceptionRequest;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionAlreadyActiveException;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionAlreadyRevokedException;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionGrantedByDirectorException;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionNotFoundException;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionTermAlreadyEndedException;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockStudentNotFoundException;
import com.red_escuela.backend.billing.debtblock.operation.GrantDebtBlockExceptionCommand;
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
    private final TermPeriodFinder termPeriodFinder;
    private final DebtBlockExceptionExpirer expirer;
    private final CurrentActorFinder currentActorFinder;
    private final BillingActorResolver actorResolver;
    private final PersonNameFinder personNames;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public DebtBlockExceptionManager(DebtBlockExceptionRepository repository, DebtBlockStudentLookup studentLookup, TermPeriodFinder termPeriodFinder,
                                     DebtBlockExceptionExpirer expirer, CurrentActorFinder currentActorFinder, BillingActorResolver actorResolver,
                                     PersonNameFinder personNames, AuditTrail auditTrail, Clock clock) {
        this.repository = repository;
        this.studentLookup = studentLookup;
        this.termPeriodFinder = termPeriodFinder;
        this.expirer = expirer;
        this.currentActorFinder = currentActorFinder;
        this.actorResolver = actorResolver;
        this.personNames = personNames;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public void requireGrantable(GrantDebtBlockExceptionCommand command) {
        if (!studentLookup.exists(command.studentId())) {
            throw new DebtBlockStudentNotFoundException(command.studentId());
        }
        LocalDateTime now = LocalDateTime.now(clock);
        expiryOf(command.termId(), now);
        if (repository.existsInEffect(command.studentId(), command.context(), null, now)) {
            throw new DebtBlockExceptionAlreadyActiveException(command.studentId());
        }
    }

    @Transactional
    public DebtBlockExceptionResponse grant(GrantDebtBlockExceptionCommand command) {
        requireGrantable(command);
        expirer.expireDueOfStudent(command.studentId());
        LocalDateTime now = LocalDateTime.now(clock);
        DebtBlockException saved = repository.saveAndFlush(DebtBlockException.grant(command.studentId(), command.context(), command.termId(),
                expiryOf(command.termId(), now), command.reason(), now, command.requestedByPersonId(), command.requestedByDirector()));
        auditTrail.record(new AuditRecord(AuditAction.DEBT_BLOCK_EXCEPTION_GRANTED, AuditEntityType.DEBT_BLOCK_EXCEPTION, saved.getId(), null,
                "{\"termId\":" + command.termId() + ",\"requestedBy\":" + command.requestedByPersonId() + ",\"expiresAt\":\"" + saved.getExpiresAt() + "\"}",
                saved.getReason()));
        return toResponses(List.of(saved), now).get(0);
    }

    @Transactional
    public DebtBlockExceptionResponse revoke(Long id, RevokeDebtBlockExceptionRequest request) {
        DebtBlockException exception = repository.findById(id).orElseThrow(() -> new DebtBlockExceptionNotFoundException(id));
        if (!exception.isActive()) {
            throw new DebtBlockExceptionAlreadyRevokedException(id);
        }
        if (exception.isGrantedByDirector() && !actorResolver.currentActorAppliesRefundsAndDebtBlocksWithoutApproval()) {
            throw new DebtBlockExceptionGrantedByDirectorException(id);
        }
        LocalDateTime now = LocalDateTime.now(clock);
        exception.revoke(request.reason().trim(), now, currentActorFinder.currentPersonId());
        DebtBlockException saved = repository.saveAndFlush(exception);
        auditTrail.record(new AuditRecord(AuditAction.DEBT_BLOCK_EXCEPTION_REVOKED, AuditEntityType.DEBT_BLOCK_EXCEPTION, id,
                "{\"studentId\":" + saved.getStudentId() + ",\"context\":\"" + saved.getContext() + "\"}", null, saved.getRevokeReason()));
        return toResponses(List.of(saved), now).get(0);
    }

    @Transactional(readOnly = true)
    public List<DebtBlockExceptionResponse> list(Long studentId) {
        return toResponses(repository.findByStudentIdOrderByGrantedAtDescIdDesc(studentId), LocalDateTime.now(clock));
    }

    private LocalDateTime expiryOf(Long termId, LocalDateTime now) {
        TermPeriodView period = termPeriodFinder.findPeriod(termId);
        if (period.endDate() == null || !period.endDate().isAfter(now)) {
            throw new DebtBlockExceptionTermAlreadyEndedException(termId);
        }
        return period.endDate();
    }

    private List<DebtBlockExceptionResponse> toResponses(List<DebtBlockException> exceptions, LocalDateTime now) {
        Set<Long> personIds = new HashSet<>();
        for (DebtBlockException exception : exceptions) {
            personIds.add(exception.getGrantedById());
            personIds.add(exception.getRevokedById());
        }
        personIds.remove(null);
        Map<Long, String> names = personNames.findFullNamesByPersonId(personIds);
        return exceptions.stream().map(exception -> DebtBlockExceptionResponse.from(exception, names, now)).toList();
    }
}

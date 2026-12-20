package com.red_escuela.backend.crm.collection.specialist;

import com.red_escuela.backend.crm.collection.domain.PaymentPromiseStatus;
import com.red_escuela.backend.crm.collection.entity.CollectionCase;
import com.red_escuela.backend.crm.collection.entity.PaymentPromise;
import com.red_escuela.backend.crm.collection.repository.CollectionCaseRepository;
import com.red_escuela.backend.crm.collection.repository.PaymentPromiseRepository;
import com.red_escuela.backend.enrollment.api.CollectionFollowUpWriter;
import com.red_escuela.backend.enrollment.api.FollowUpTaskView;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Component
public class BrokenPaymentPromiseFlagger {

    private final PaymentPromiseRepository promiseRepository;
    private final CollectionCaseRepository caseRepository;
    private final PaymentPromiseStatusResolver statusResolver;
    private final CollectionFollowUpWriter followUpWriter;
    private final StudentFinder studentFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public BrokenPaymentPromiseFlagger(PaymentPromiseRepository promiseRepository, CollectionCaseRepository caseRepository,
                                       PaymentPromiseStatusResolver statusResolver, CollectionFollowUpWriter followUpWriter,
                                       StudentFinder studentFinder, AuditTrail auditTrail, Clock clock) {
        this.promiseRepository = promiseRepository;
        this.caseRepository = caseRepository;
        this.statusResolver = statusResolver;
        this.followUpWriter = followUpWriter;
        this.studentFinder = studentFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Long> unsettledDueIds() {
        return promiseRepository.findUnsettledIdsDueBefore(LocalDate.now(clock));
    }

    @Transactional
    public boolean settle(Long promiseId) {
        PaymentPromise promise = promiseRepository.findById(promiseId).orElseThrow();
        if (promise.getSettledAt() != null) {
            return false;
        }
        CollectionCase collectionCase = caseRepository.findById(promise.getCollectionCaseId()).orElseThrow();
        LocalDateTime now = LocalDateTime.now(clock);
        if (statusResolver.resolve(promise, collectionCase.getStudentId()) != PaymentPromiseStatus.BROKEN) {
            promise.settleAsFulfilled(now);
            promiseRepository.save(promise);
            return false;
        }
        Long personId = studentFinder.requirePersonIdByStudentId(collectionCase.getStudentId());
        Long assigneeId = Objects.requireNonNullElse(collectionCase.getAssigneePersonId(), promise.getRegisteredByPersonId());
        FollowUpTaskView task = followUpWriter.createTask(personId,
                "Promesa de pago incumplida: se había prometido pagar el " + promise.getPromisedDate(), LocalDate.now(clock),
                assigneeId, promise.getRegisteredByPersonId(), now);
        promise.settleAsBroken(task.id(), now);
        promiseRepository.save(promise);
        auditTrail.record(new AuditRecord(AuditAction.PAYMENT_PROMISE_BROKEN, AuditEntityType.PAYMENT_PROMISE, promise.getId(),
                null, "taskId=" + task.id() + ",assigneePersonId=" + assigneeId, null));
        return true;
    }
}

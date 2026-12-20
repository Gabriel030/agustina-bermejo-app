package com.red_escuela.backend.crm.collection.specialist;

import com.red_escuela.backend.crm.collection.dto.PaymentPromiseRequest;
import com.red_escuela.backend.crm.collection.dto.RegisterCollectionContactRequest;
import com.red_escuela.backend.crm.collection.entity.CollectionCase;
import com.red_escuela.backend.crm.collection.entity.PaymentPromise;
import com.red_escuela.backend.crm.collection.exception.PaymentPromiseAmountInvalidException;
import com.red_escuela.backend.crm.collection.exception.PaymentPromiseDateInPastException;
import com.red_escuela.backend.crm.collection.repository.PaymentPromiseRepository;
import com.red_escuela.backend.enrollment.api.CollectionFollowUpWriter;
import com.red_escuela.backend.enrollment.api.FollowUpContactView;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class CollectionContactRegistrar {

    private final CollectionCaseKeeper caseKeeper;
    private final CollectionFollowUpWriter followUpWriter;
    private final PaymentPromiseRepository promiseRepository;
    private final StudentFinder studentFinder;
    private final CurrentPersonService currentPersonService;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public CollectionContactRegistrar(CollectionCaseKeeper caseKeeper, CollectionFollowUpWriter followUpWriter,
                                      PaymentPromiseRepository promiseRepository, StudentFinder studentFinder,
                                      CurrentPersonService currentPersonService, AuditTrail auditTrail, Clock clock) {
        this.caseKeeper = caseKeeper;
        this.followUpWriter = followUpWriter;
        this.promiseRepository = promiseRepository;
        this.studentFinder = studentFinder;
        this.currentPersonService = currentPersonService;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public Long register(Long studentId, RegisterCollectionContactRequest request) {
        LocalDateTime now = LocalDateTime.now(clock);
        validate(request.promise(), now.toLocalDate());
        CollectionCase collectionCase = caseKeeper.obtain(studentId);
        Long personId = studentFinder.requirePersonIdByStudentId(studentId);
        Long authorId = currentPersonService.resolveCurrentPerson().getId();
        FollowUpContactView contact = followUpWriter.registerContact(personId, request.type(), request.note().strip(), authorId, now);
        auditTrail.record(new AuditRecord(AuditAction.COLLECTION_CONTACT_REGISTERED, AuditEntityType.COLLECTION_CONTACT,
                contact.id(), null, "type=" + contact.type(), null));
        if (request.promise() != null) {
            PaymentPromise promise = promiseRepository.saveAndFlush(PaymentPromise.register(collectionCase.getId(), contact.id(),
                    request.promise().promisedDate(), request.promise().promisedAmount(), authorId, now));
            auditTrail.record(new AuditRecord(AuditAction.PAYMENT_PROMISE_REGISTERED, AuditEntityType.PAYMENT_PROMISE,
                    promise.getId(), null, promise.auditSnapshot(), null));
        }
        return contact.id();
    }

    private static void validate(PaymentPromiseRequest promise, LocalDate today) {
        if (promise == null) {
            return;
        }
        if (promise.promisedDate().isBefore(today)) {
            throw new PaymentPromiseDateInPastException();
        }
        if (promise.promisedAmount() != null && promise.promisedAmount().amount().signum() <= 0) {
            throw new PaymentPromiseAmountInvalidException();
        }
    }
}

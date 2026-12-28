package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.academicstructure.api.PublishedPlanMappingFinder;
import com.red_escuela.backend.enrollment.exception.PlanMappingNotPublishedException;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.enrollment.exception.PlanTransitionBatchNotFoundException;
import com.red_escuela.backend.enrollment.exception.PlanTransitionDecisionsPendingException;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatch;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionDecision;
import com.red_escuela.backend.enrollment.repository.PlanTransitionBatchRepository;
import com.red_escuela.backend.enrollment.repository.PlanTransitionCandidateRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlanTransitionBatchSigner {

    private final PlanTransitionBatchRepository batchRepository;
    private final PlanTransitionCandidateRepository candidateRepository;
    private final CurrentActorFinder currentActorFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;
    private final PublishedPlanMappingFinder publishedPlanMappingFinder;

    public PlanTransitionBatchSigner(PlanTransitionBatchRepository batchRepository,
                                     PlanTransitionCandidateRepository candidateRepository,
                                     CurrentActorFinder currentActorFinder, AuditTrail auditTrail, Clock clock,
                                     PublishedPlanMappingFinder publishedPlanMappingFinder) {
        this.publishedPlanMappingFinder = publishedPlanMappingFinder;
        this.batchRepository = batchRepository;
        this.candidateRepository = candidateRepository;
        this.currentActorFinder = currentActorFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public void submit(Long batchId) {
        PlanTransitionBatch batch = lock(batchId);
        batch.requireSubmittable();
        requireBoundMappingPublished(batch);
        long pending = candidateRepository.countByBatchIdAndDecision(batchId, PlanTransitionDecision.PENDING);
        if (pending > 0) {
            throw new PlanTransitionDecisionsPendingException(batchId, pending);
        }
        String before = batch.snapshot();
        batch.submit(currentActorFinder.currentPersonId(), LocalDateTime.now(clock));
        audit(AuditAction.PLAN_TRANSITION_BATCH_SUBMITTED, batch, before, null);
    }

    @Transactional
    public void returnWithObservations(Long batchId, String observations) {
        PlanTransitionBatch batch = lock(batchId);
        String before = batch.snapshot();
        batch.returnToReview(currentActorFinder.currentPersonId(), LocalDateTime.now(clock), observations);
        audit(AuditAction.PLAN_TRANSITION_BATCH_RETURNED, batch, before, observations);
    }

    @Transactional
    public void approve(Long batchId) {
        PlanTransitionBatch batch = lock(batchId);
        requireBoundMappingPublished(batch);
        String before = batch.snapshot();
        batch.approve(currentActorFinder.currentPersonId(), LocalDateTime.now(clock));
        audit(AuditAction.PLAN_TRANSITION_BATCH_APPROVED, batch, before, null);
    }

    private void requireBoundMappingPublished(PlanTransitionBatch batch) {
        publishedPlanMappingFinder.findPublishedMappingId(batch.getFromPlanId(), batch.getToPlanId())
                .filter(batch.getMappingId()::equals)
                .orElseThrow(() -> new PlanMappingNotPublishedException(batch.getFromPlanId(), batch.getToPlanId()));
    }

    private void audit(AuditAction action, PlanTransitionBatch batch, String before, String reason) {
        auditTrail.record(new AuditRecord(action, AuditEntityType.PLAN_TRANSITION_BATCH, batch.getId(), before,
                batch.snapshot(), reason));
    }

    private PlanTransitionBatch lock(Long batchId) {
        return batchRepository.findByIdForUpdate(batchId)
                .orElseThrow(() -> new PlanTransitionBatchNotFoundException(batchId));
    }
}

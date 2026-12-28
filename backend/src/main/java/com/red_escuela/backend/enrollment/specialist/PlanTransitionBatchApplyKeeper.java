package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.academicstructure.api.PublishedPlanMappingFinder;
import com.red_escuela.backend.enrollment.exception.PlanMappingNotPublishedException;
import com.red_escuela.backend.enrollment.exception.PlanTransitionBatchNotFoundException;
import com.red_escuela.backend.enrollment.exception.PlanTransitionCandidateNotApplicableException;
import com.red_escuela.backend.enrollment.exception.PlanTransitionCandidateNotFoundException;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatch;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatchStatus;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionCandidate;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionResult;
import com.red_escuela.backend.enrollment.repository.PlanTransitionBatchRepository;
import com.red_escuela.backend.enrollment.repository.PlanTransitionCandidateRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlanTransitionBatchApplyKeeper {

    private final PlanTransitionBatchRepository batchRepository;
    private final PlanTransitionCandidateRepository candidateRepository;
    private final PublishedPlanMappingFinder publishedPlanMappingFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public PlanTransitionBatchApplyKeeper(PlanTransitionBatchRepository batchRepository,
                                          PlanTransitionCandidateRepository candidateRepository,
                                          PublishedPlanMappingFinder publishedPlanMappingFinder,
                                          AuditTrail auditTrail, Clock clock) {
        this.batchRepository = batchRepository;
        this.candidateRepository = candidateRepository;
        this.publishedPlanMappingFinder = publishedPlanMappingFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public List<Long> startBatch(Long batchId) {
        open(batchId);
        return candidateRepository.findByBatchIdOrderById(batchId).stream()
                .filter(PlanTransitionCandidate::isAwaitingApplication)
                .map(PlanTransitionCandidate::getId)
                .toList();
    }

    @Transactional
    public List<Long> startCandidate(Long batchId, Long candidateId) {
        open(batchId);
        PlanTransitionCandidate candidate = candidateRepository.findByIdAndBatchId(candidateId, batchId)
                .orElseThrow(() -> new PlanTransitionCandidateNotFoundException(batchId, candidateId));
        if (candidate.isAwaitingApplication()) {
            return List.of(candidateId);
        }
        if (candidate.getResult() == PlanTransitionResult.APPLIED) {
            return List.of();
        }
        throw new PlanTransitionCandidateNotApplicableException(candidateId);
    }

    @Transactional
    public PlanTransitionBatchStatus finish(Long batchId, int appliedCount, int staleCount) {
        PlanTransitionBatch batch = lock(batchId);
        if (batch.getStatus() == PlanTransitionBatchStatus.APPLYING) {
            String before = batch.snapshot();
            boolean awaiting = candidateRepository.findByBatchIdOrderById(batchId).stream()
                    .anyMatch(PlanTransitionCandidate::isAwaitingApplication);
            batch.finishApplying(staleCount > 0, awaiting, LocalDateTime.now(clock));
            auditTrail.record(new AuditRecord(AuditAction.PLAN_TRANSITION_BATCH_APPLIED,
                    AuditEntityType.PLAN_TRANSITION_BATCH, batchId, before,
                    "{\"status\":\"" + batch.getStatus() + "\",\"applied\":" + appliedCount + ",\"skippedStale\":"
                            + staleCount + "}", null));
        }
        return batch.getStatus();
    }

    private void open(Long batchId) {
        PlanTransitionBatch batch = lock(batchId);
        batch.requireAppliable();
        publishedPlanMappingFinder.findPublishedMappingId(batch.getFromPlanId(), batch.getToPlanId())
                .filter(batch.getMappingId()::equals)
                .orElseThrow(() -> new PlanMappingNotPublishedException(batch.getFromPlanId(), batch.getToPlanId()));
        batch.startApplying();
    }

    private PlanTransitionBatch lock(Long batchId) {
        return batchRepository.findByIdForUpdate(batchId)
                .orElseThrow(() -> new PlanTransitionBatchNotFoundException(batchId));
    }
}

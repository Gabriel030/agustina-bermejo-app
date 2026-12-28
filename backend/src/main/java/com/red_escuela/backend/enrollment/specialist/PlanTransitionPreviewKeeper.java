package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.academicstructure.api.PublishedPlanMappingFinder;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatch;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionCandidate;
import com.red_escuela.backend.enrollment.exception.PlanMappingNotPublishedException;
import com.red_escuela.backend.enrollment.exception.PlanTransitionBatchNotFoundException;
import com.red_escuela.backend.enrollment.exception.PlanTransitionBatchNotPreviewableException;
import com.red_escuela.backend.enrollment.repository.PlanTransitionBatchRepository;
import com.red_escuela.backend.enrollment.repository.PlanTransitionCandidateRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlanTransitionPreviewKeeper {

    private final PlanTransitionBatchRepository batchRepository;
    private final PlanTransitionCandidateRepository candidateRepository;
    private final PublishedPlanMappingFinder publishedPlanMappingFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public PlanTransitionPreviewKeeper(PlanTransitionBatchRepository batchRepository,
                                       PlanTransitionCandidateRepository candidateRepository,
                                       PublishedPlanMappingFinder publishedPlanMappingFinder, AuditTrail auditTrail,
                                       Clock clock) {
        this.batchRepository = batchRepository;
        this.candidateRepository = candidateRepository;
        this.publishedPlanMappingFinder = publishedPlanMappingFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PlanTransitionBatch open(Long batchId) {
        PlanTransitionBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new PlanTransitionBatchNotFoundException(batchId));
        requirePreviewable(batch);
        requirePublishedMapping(batch);
        return batch;
    }

    @Transactional
    public void record(Long batchId, List<PlanTransitionCandidate> candidates) {
        PlanTransitionBatch batch = batchRepository.findByIdForUpdate(batchId)
                .orElseThrow(() -> new PlanTransitionBatchNotFoundException(batchId));
        requirePreviewable(batch);
        String before = batch.snapshot();
        batch.bindMapping(requirePublishedMapping(batch));
        Map<Long, PlanTransitionCandidate> previous = candidateRepository.findByBatchIdOrderById(batchId).stream()
                .collect(Collectors.toMap(PlanTransitionCandidate::getProgramEnrollmentId, Function.identity()));
        candidates.forEach(candidate -> Optional.ofNullable(previous.get(candidate.getProgramEnrollmentId()))
                .ifPresent(candidate::carryDecisionFrom));
        candidateRepository.deleteUnappliedByBatchId(batchId);
        candidateRepository.saveAll(candidates);
        batch.markPreviewed(LocalDateTime.now(clock));
        batchRepository.saveAndFlush(batch);
        auditTrail.record(new AuditRecord(AuditAction.PLAN_TRANSITION_BATCH_PREVIEWED,
                AuditEntityType.PLAN_TRANSITION_BATCH, batchId, before, batch.snapshot(), null));
    }

    private void requirePreviewable(PlanTransitionBatch batch) {
        if (!batch.acceptsPreview()) {
            throw new PlanTransitionBatchNotPreviewableException(batch.getId());
        }
    }

    private Long requirePublishedMapping(PlanTransitionBatch batch) {
        return publishedPlanMappingFinder.findPublishedMappingId(batch.getFromPlanId(), batch.getToPlanId())
                .orElseThrow(() -> new PlanMappingNotPublishedException(batch.getFromPlanId(), batch.getToPlanId()));
    }
}

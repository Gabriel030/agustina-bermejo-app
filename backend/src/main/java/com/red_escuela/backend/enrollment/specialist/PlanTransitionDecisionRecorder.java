package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.enrollment.dto.PlanTransitionDecisionRequest;
import com.red_escuela.backend.enrollment.exception.PlanTransitionBatchNotFoundException;
import com.red_escuela.backend.enrollment.exception.PlanTransitionCandidateNotFoundException;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatch;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionCandidate;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionDecision;
import com.red_escuela.backend.enrollment.repository.PlanTransitionBatchRepository;
import com.red_escuela.backend.enrollment.repository.PlanTransitionCandidateRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlanTransitionDecisionRecorder {

    public record Outcome(int updatedCount, int skippedBlockedCount) {
    }

    private final PlanTransitionBatchRepository batchRepository;
    private final PlanTransitionCandidateRepository candidateRepository;
    private final CurrentActorFinder currentActorFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public PlanTransitionDecisionRecorder(PlanTransitionBatchRepository batchRepository,
                                          PlanTransitionCandidateRepository candidateRepository,
                                          CurrentActorFinder currentActorFinder, AuditTrail auditTrail,
                                          Clock clock) {
        this.batchRepository = batchRepository;
        this.candidateRepository = candidateRepository;
        this.currentActorFinder = currentActorFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public Outcome record(Long batchId, PlanTransitionDecisionRequest request) {
        PlanTransitionBatch batch = batchRepository.findByIdForUpdate(batchId)
                .orElseThrow(() -> new PlanTransitionBatchNotFoundException(batchId));
        batch.requireDecidable();
        List<PlanTransitionCandidate> targets = targetsOf(batchId, request);
        List<PlanTransitionCandidate> admitted = request.category() == null ? targets : targets.stream()
                .filter(candidate -> candidate.admits(request.decision()))
                .toList();
        String reason = request.normalizedReason();
        Long deciderId = currentActorFinder.currentPersonId();
        LocalDateTime now = LocalDateTime.now(clock);
        List<PlanTransitionCandidate> changed = admitted.stream()
                .filter(candidate -> candidate.decide(request.decision(), reason, deciderId, now))
                .toList();
        if (!changed.isEmpty()) {
            reopenReview(batch, request.decision(), reason, changed);
        }
        return new Outcome(changed.size(), targets.size() - admitted.size());
    }

    private void reopenReview(PlanTransitionBatch batch, PlanTransitionDecision decision, String reason,
                              List<PlanTransitionCandidate> changed) {
        String before = batch.snapshot();
        batch.reopenReview();
        String enrollmentIds = changed.stream()
                .map(candidate -> String.valueOf(candidate.getProgramEnrollmentId()))
                .collect(Collectors.joining(",", "[", "]"));
        auditTrail.record(new AuditRecord(AuditAction.PLAN_TRANSITION_BATCH_DECIDED,
                AuditEntityType.PLAN_TRANSITION_BATCH, batch.getId(), before,
                "{\"status\":\"" + batch.getStatus() + "\",\"decision\":\"" + decision
                        + "\",\"programEnrollmentIds\":" + enrollmentIds + "}", reason));
        if (decision == PlanTransitionDecision.POSTPONE) {
            changed.forEach(candidate -> auditTrail.record(new AuditRecord(AuditAction.PLAN_TRANSITION_POSTPONED,
                    AuditEntityType.PLAN_TRANSITION_BATCH, batch.getId(), null,
                    "{\"programEnrollmentId\":" + candidate.getProgramEnrollmentId() + "}", reason)));
        }
    }

    private List<PlanTransitionCandidate> targetsOf(Long batchId, PlanTransitionDecisionRequest request) {
        List<PlanTransitionCandidate> candidates = candidateRepository.findByBatchIdOrderById(batchId);
        if (request.category() != null) {
            return candidates.stream()
                    .filter(candidate -> candidate.getCategories().contains(request.category()))
                    .toList();
        }
        Set<Long> knownIds = candidates.stream().map(PlanTransitionCandidate::getId).collect(Collectors.toSet());
        request.candidateIds().stream()
                .filter(id -> !knownIds.contains(id))
                .findFirst()
                .ifPresent(id -> {
                    throw new PlanTransitionCandidateNotFoundException(batchId, id);
                });
        return candidates.stream()
                .filter(candidate -> request.candidateIds().contains(candidate.getId()))
                .toList();
    }
}

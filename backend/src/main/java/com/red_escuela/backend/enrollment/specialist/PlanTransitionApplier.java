package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.enrollment.dto.PlanTransitionApplyResponse;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionResult;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PlanTransitionApplier {

    private static final Logger LOG = LoggerFactory.getLogger(PlanTransitionApplier.class);

    private final PlanTransitionApplySettings settings;
    private final PlanTransitionBatchApplyKeeper batchKeeper;
    private final StudentPlanTransitioner studentTransitioner;

    public PlanTransitionApplier(PlanTransitionApplySettings settings, PlanTransitionBatchApplyKeeper batchKeeper,
                                 StudentPlanTransitioner studentTransitioner) {
        this.settings = settings;
        this.batchKeeper = batchKeeper;
        this.studentTransitioner = studentTransitioner;
    }

    public PlanTransitionApplyResponse applyBatch(Long batchId) {
        settings.requireApplyEnabled();
        return transitionAll(batchId, batchKeeper.startBatch(batchId));
    }

    public PlanTransitionApplyResponse applyCandidate(Long batchId, Long candidateId) {
        settings.requireApplyEnabled();
        return transitionAll(batchId, batchKeeper.startCandidate(batchId, candidateId));
    }

    private PlanTransitionApplyResponse transitionAll(Long batchId, List<Long> candidateIds) {
        int applied = 0;
        int skippedStale = 0;
        int failed = 0;
        for (Long candidateId : candidateIds) {
            PlanTransitionResult result = transitionOne(batchId, candidateId).orElse(null);
            applied += result == PlanTransitionResult.APPLIED ? 1 : 0;
            skippedStale += result == PlanTransitionResult.SKIPPED_STALE ? 1 : 0;
            failed += result == PlanTransitionResult.FAILED ? 1 : 0;
        }
        return new PlanTransitionApplyResponse(batchId, batchKeeper.finish(batchId, applied, skippedStale), applied,
                skippedStale, failed);
    }

    private Optional<PlanTransitionResult> transitionOne(Long batchId, Long candidateId) {
        try {
            return studentTransitioner.transition(batchId, candidateId);
        } catch (RuntimeException exception) {
            LOG.warn("No se pudo aplicar el pase del candidato {} del lote {}", candidateId, batchId, exception);
            studentTransitioner.markFailed(batchId, candidateId);
            return Optional.of(PlanTransitionResult.FAILED);
        }
    }
}

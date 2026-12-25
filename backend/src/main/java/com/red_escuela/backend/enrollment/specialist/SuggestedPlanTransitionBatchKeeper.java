package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatch;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatchStatus;
import com.red_escuela.backend.enrollment.policy.PlanTransitionRecommendation;
import com.red_escuela.backend.enrollment.repository.PlanTransitionBatchRepository;
import com.red_escuela.backend.enrollment.repository.PlanTransitionCandidateRepository;
import com.red_escuela.backend.identity.api.SystemBillingPersonFinder;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SuggestedPlanTransitionBatchKeeper {

    static final String SUGGESTION_NOTES = "Lote sugerido al cierre del período: alumnos fuera de plazo";

    private static final Set<PlanTransitionBatchStatus> RECALCULABLE =
            EnumSet.of(PlanTransitionBatchStatus.DRAFT, PlanTransitionBatchStatus.PREVIEWED);
    private static final Set<PlanTransitionBatchStatus> IN_PROGRESS = EnumSet.of(PlanTransitionBatchStatus.IN_REVIEW,
            PlanTransitionBatchStatus.SUBMITTED, PlanTransitionBatchStatus.APPROVED, PlanTransitionBatchStatus.APPLYING);

    private final PlanTransitionBatchRepository batchRepository;
    private final PlanTransitionCandidateRepository candidateRepository;
    private final PlanTransitionBatchCreator batchCreator;
    private final SystemBillingPersonFinder systemPersonFinder;

    public SuggestedPlanTransitionBatchKeeper(PlanTransitionBatchRepository batchRepository,
                                              PlanTransitionCandidateRepository candidateRepository,
                                              PlanTransitionBatchCreator batchCreator,
                                              SystemBillingPersonFinder systemPersonFinder) {
        this.batchRepository = batchRepository;
        this.candidateRepository = candidateRepository;
        this.batchCreator = batchCreator;
        this.systemPersonFinder = systemPersonFinder;
    }

    @Transactional(readOnly = true)
    public Optional<Long> findRecalculableBatchId(Long fromPlanId, Long toPlanId) {
        return batchRepository.findFirstByFromPlanIdAndToPlanIdAndStatusInOrderByIdDesc(fromPlanId, toPlanId, RECALCULABLE)
                .map(PlanTransitionBatch::getId);
    }

    @Transactional(readOnly = true)
    public boolean hasBatchInProgress(Long fromPlanId, Long toPlanId) {
        return batchRepository.existsByFromPlanIdAndToPlanIdAndStatusIn(fromPlanId, toPlanId, IN_PROGRESS);
    }

    @Transactional(readOnly = true)
    public long countRecommendedToApply(Long batchId) {
        return candidateRepository.countByBatchIdAndRecommendation(batchId, PlanTransitionRecommendation.APPLY);
    }

    @Transactional
    public Long createSuggestedBatch(Long fromPlanId, Long toPlanId) {
        return batchCreator.createOnBehalfOf(systemPersonFinder.systemBillingPersonId(), fromPlanId, toPlanId,
                SUGGESTION_NOTES);
    }
}

package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.enrollment.dto.PlanTransitionDecisionCountResponse;
import com.red_escuela.backend.enrollment.dto.PlanTransitionBatchResponse;
import com.red_escuela.backend.enrollment.dto.PlanTransitionCategoryCountResponse;
import com.red_escuela.backend.enrollment.dto.PlanTransitionCategoryResponse;
import com.red_escuela.backend.enrollment.dto.PlanTransitionRecommendationCountResponse;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatch;
import com.red_escuela.backend.enrollment.exception.PlanTransitionBatchNotFoundException;
import com.red_escuela.backend.enrollment.repository.PlanTransitionBatchRepository;
import com.red_escuela.backend.enrollment.repository.PlanTransitionCandidateRepository;
import com.red_escuela.backend.enrollment.repository.PlanTransitionCandidateRepository.CategoryCount;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PlanTransitionBatchReader {

    private final PlanTransitionBatchRepository batchRepository;
    private final PlanTransitionCandidateRepository candidateRepository;

    public PlanTransitionBatchReader(PlanTransitionBatchRepository batchRepository,
                                     PlanTransitionCandidateRepository candidateRepository) {
        this.batchRepository = batchRepository;
        this.candidateRepository = candidateRepository;
    }

    public PlanTransitionBatchResponse get(Long batchId) {
        PlanTransitionBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new PlanTransitionBatchNotFoundException(batchId));
        return new PlanTransitionBatchResponse(batch.getId(), batch.getFromPlanId(), batch.getToPlanId(),
                batch.getMappingId(), batch.getStatus(), batch.getCreatedAt(), batch.getPreviewedAt(),
                batch.getNotes(), candidateRepository.countByBatchId(batchId),
                categoryCountsOf(candidateRepository.countByCategory(batchId)),
                categoryCountsOf(candidateRepository.countByPrincipalCategory(batchId)),
                recommendationCountsOf(batchId), decisionCountsOf(batchId),
                batch.getSubmittedById(), batch.getSubmittedAt(), batch.getApprovedById(), batch.getApprovedAt(),
                batch.getReturnedAt(), batch.getReturnedNotes());
    }

    private List<PlanTransitionDecisionCountResponse> decisionCountsOf(Long batchId) {
        return candidateRepository.countByDecision(batchId).stream()
                .sorted(Comparator.comparing(count -> count.getDecision()))
                .map(count -> new PlanTransitionDecisionCountResponse(count.getDecision(), count.getTotal()))
                .toList();
    }

    private static List<PlanTransitionCategoryCountResponse> categoryCountsOf(List<CategoryCount> counts) {
        return counts.stream()
                .sorted(Comparator.comparing(CategoryCount::getCategory))
                .map(count -> new PlanTransitionCategoryCountResponse(
                        PlanTransitionCategoryResponse.of(count.getCategory()), count.getTotal()))
                .toList();
    }

    private List<PlanTransitionRecommendationCountResponse> recommendationCountsOf(Long batchId) {
        return candidateRepository.countByRecommendation(batchId).stream()
                .sorted(Comparator.comparing(count -> count.getRecommendation()))
                .map(count -> new PlanTransitionRecommendationCountResponse(count.getRecommendation(), count.getTotal()))
                .toList();
    }
}

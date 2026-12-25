package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.academicstructure.api.PublishedPlanMappingFinder;
import com.red_escuela.backend.academicstructure.api.PublishedPlanMappingRef;
import com.red_escuela.backend.enrollment.dto.PlanTransitionSuggestionSummary;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionSuggestionOutcome;
import com.red_escuela.backend.shared.scheduling.ScheduledJobItemCounter;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PlanTransitionSuggester {

    private static final Logger LOG = LoggerFactory.getLogger(PlanTransitionSuggester.class);
    private static final String JOB = "PlanTransitionSuggestionJob";

    private final PublishedPlanMappingFinder publishedPlanMappingFinder;
    private final SuggestedPlanTransitionBatchKeeper batchKeeper;
    private final PlanTransitionPreviewGenerator previewGenerator;
    private final PlanTransitionSuggestionAnnouncer announcer;
    private final ScheduledJobItemCounter itemCounter;

    public PlanTransitionSuggester(PublishedPlanMappingFinder publishedPlanMappingFinder,
                                   SuggestedPlanTransitionBatchKeeper batchKeeper,
                                   PlanTransitionPreviewGenerator previewGenerator,
                                   PlanTransitionSuggestionAnnouncer announcer, ScheduledJobItemCounter itemCounter) {
        this.publishedPlanMappingFinder = publishedPlanMappingFinder;
        this.batchKeeper = batchKeeper;
        this.previewGenerator = previewGenerator;
        this.announcer = announcer;
        this.itemCounter = itemCounter;
    }

    public PlanTransitionSuggestionSummary suggestForEveryPublishedMapping() {
        Map<PlanTransitionSuggestionOutcome, Integer> outcomes = new EnumMap<>(PlanTransitionSuggestionOutcome.class);
        for (PublishedPlanMappingRef mapping : publishedPlanMappingFinder.findAllPublished()) {
            outcomes.merge(suggestSafely(mapping), 1, Integer::sum);
        }
        return new PlanTransitionSuggestionSummary(countOf(outcomes, PlanTransitionSuggestionOutcome.CREATED),
                countOf(outcomes, PlanTransitionSuggestionOutcome.RECALCULATED),
                countOf(outcomes, PlanTransitionSuggestionOutcome.SKIPPED_IN_PROGRESS),
                countOf(outcomes, PlanTransitionSuggestionOutcome.WITHOUT_CANDIDATES),
                countOf(outcomes, PlanTransitionSuggestionOutcome.FAILED));
    }

    private int countOf(Map<PlanTransitionSuggestionOutcome, Integer> outcomes, PlanTransitionSuggestionOutcome outcome) {
        return outcomes.getOrDefault(outcome, 0);
    }

    private PlanTransitionSuggestionOutcome suggestSafely(PublishedPlanMappingRef mapping) {
        try {
            PlanTransitionSuggestionOutcome outcome = suggest(mapping.fromPlanId(), mapping.toPlanId());
            itemCounter.success(JOB);
            return outcome;
        } catch (RuntimeException exception) {
            itemCounter.failure(JOB);
            LOG.error("No se pudo armar el lote sugerido del pase de plan {} a {}", mapping.fromPlanId(),
                    mapping.toPlanId(), exception);
            return PlanTransitionSuggestionOutcome.FAILED;
        }
    }

    private PlanTransitionSuggestionOutcome suggest(Long fromPlanId, Long toPlanId) {
        if (batchKeeper.hasBatchInProgress(fromPlanId, toPlanId)) {
            return PlanTransitionSuggestionOutcome.SKIPPED_IN_PROGRESS;
        }
        Optional<Long> recalculableBatchId = batchKeeper.findRecalculableBatchId(fromPlanId, toPlanId);
        if (recalculableBatchId.isPresent()) {
            return recalculate(recalculableBatchId.get(), fromPlanId, toPlanId);
        }
        return createWhenThereAreCandidates(fromPlanId, toPlanId);
    }

    private PlanTransitionSuggestionOutcome recalculate(Long batchId, Long fromPlanId, Long toPlanId) {
        long previousCount = batchKeeper.countRecommendedToApply(batchId);
        previewGenerator.generate(batchId);
        long currentCount = batchKeeper.countRecommendedToApply(batchId);
        if (currentCount > 0 && currentCount != previousCount) {
            announcer.announce(batchId, fromPlanId, toPlanId, currentCount);
        }
        return PlanTransitionSuggestionOutcome.RECALCULATED;
    }

    private PlanTransitionSuggestionOutcome createWhenThereAreCandidates(Long fromPlanId, Long toPlanId) {
        if (previewGenerator.countRecommendedToApply(fromPlanId, toPlanId) == 0) {
            return PlanTransitionSuggestionOutcome.WITHOUT_CANDIDATES;
        }
        Long batchId = batchKeeper.createSuggestedBatch(fromPlanId, toPlanId);
        previewGenerator.generate(batchId);
        announcer.announce(batchId, fromPlanId, toPlanId, batchKeeper.countRecommendedToApply(batchId));
        return PlanTransitionSuggestionOutcome.CREATED;
    }
}

package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatch;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionCandidate;
import com.red_escuela.backend.enrollment.policy.PlanTransitionAssessmentPolicy;
import com.red_escuela.backend.enrollment.policy.PlanTransitionRecommendation;
import com.red_escuela.backend.enrollment.policy.PlanTransitionRecommendationPolicy;
import com.red_escuela.backend.enrollment.policy.TransitionAssessment;
import com.red_escuela.backend.enrollment.policy.TransitionCategory;
import com.red_escuela.backend.enrollment.policy.TransitionEnrollmentStanding;
import com.red_escuela.backend.enrollment.policy.TransitionRecommendation;
import com.red_escuela.backend.enrollment.policy.TransitionStudentFacts;
import com.red_escuela.backend.enrollment.policy.TransitionVerdict;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository.TransitionSourceRow;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PlanTransitionPreviewGenerator {

    private static final Logger LOG = LoggerFactory.getLogger(PlanTransitionPreviewGenerator.class);

    private final PlanTransitionAssessmentPolicy assessmentPolicy = new PlanTransitionAssessmentPolicy();
    private final PlanTransitionRecommendationPolicy recommendationPolicy = new PlanTransitionRecommendationPolicy();
    private final PlanTransitionPreviewKeeper previewKeeper;
    private final TransitionFactsReader factsReader;
    private final TransitionFactsSealer factsSealer;

    public PlanTransitionPreviewGenerator(PlanTransitionPreviewKeeper previewKeeper,
                                          TransitionFactsReader factsReader, TransitionFactsSealer factsSealer) {
        this.previewKeeper = previewKeeper;
        this.factsReader = factsReader;
        this.factsSealer = factsSealer;
    }

    public void generate(Long batchId) {
        PlanTransitionBatch batch = previewKeeper.open(batchId);
        TransitionPreviewContext context = factsReader.contextOf(batchId, batch.getFromPlanId(), batch.getToPlanId());
        List<PlanTransitionCandidate> candidates = new ArrayList<>();
        for (TransitionSourceRow source : factsReader.findSources(batch.getFromPlanId())) {
            candidateOf(context, source).ifPresent(candidates::add);
        }
        previewKeeper.record(batchId, candidates);
    }

    public long countRecommendedToApply(Long fromPlanId, Long toPlanId) {
        TransitionPreviewContext context = factsReader.contextOf(null, fromPlanId, toPlanId);
        return factsReader.findSources(fromPlanId).stream()
                .map(source -> assessmentPolicy.assess(readFactsOrUnreadable(context, source)))
                .map(recommendationPolicy::recommend)
                .filter(recommendation -> recommendation.recommendation() == PlanTransitionRecommendation.APPLY)
                .count();
    }

    private Optional<PlanTransitionCandidate> candidateOf(TransitionPreviewContext context, TransitionSourceRow source) {
        TransitionStudentFacts facts = readFactsOrUnreadable(context, source);
        TransitionAssessment assessment = assessmentPolicy.assess(facts);
        if (assessment.verdict() == TransitionVerdict.EXCLUDED) {
            return Optional.empty();
        }
        TransitionRecommendation recommendation = recommendationPolicy.recommend(assessment);
        SealedTransitionFacts sealed = factsSealer.seal(facts);
        TransitionCategory principal = assessment.principal().orElseThrow();
        return Optional.of(PlanTransitionCandidate.previewed(context.batchId(), source.getEnrollmentId(),
                assessment.categories(), principal, assessment.verdict(), sealed.snapshotJson(), sealed.hash(),
                recommendation.recommendation(), recommendation.reason()));
    }

    private TransitionStudentFacts readFactsOrUnreadable(TransitionPreviewContext context, TransitionSourceRow source) {
        try {
            return factsReader.read(context, source);
        } catch (RuntimeException exception) {
            LOG.warn("No se pudieron leer los hechos de la inscripción {} para el lote {}", source.getEnrollmentId(),
                    context.batchId(), exception);
            return new TransitionStudentFacts(TransitionEnrollmentStanding.ACTIVE, false, false, null, null,
                    context.effectiveFrom(), context.today(), List.of(), List.of());
        }
    }
}

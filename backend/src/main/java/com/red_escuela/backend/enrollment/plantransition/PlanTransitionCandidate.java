package com.red_escuela.backend.enrollment.plantransition;

import com.red_escuela.backend.enrollment.exception.PlanTransitionCandidateBlockedException;
import com.red_escuela.backend.enrollment.exception.PlanTransitionDecisionReasonRequiredException;
import java.time.LocalDateTime;
import java.util.Objects;
import com.red_escuela.backend.enrollment.policy.PlanTransitionRecommendation;
import com.red_escuela.backend.enrollment.policy.TransitionCategory;
import com.red_escuela.backend.enrollment.policy.TransitionVerdict;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.EnumSet;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "plan_transition_candidate")
public class PlanTransitionCandidate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_id", nullable = false, updatable = false)
    private Long batchId;

    @Column(name = "program_enrollment_id", nullable = false, updatable = false)
    private Long programEnrollmentId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "plan_transition_candidate_category", joinColumns = @JoinColumn(name = "candidate_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false)
    private Set<TransitionCategory> categories = EnumSet.noneOf(TransitionCategory.class);

    @Enumerated(EnumType.STRING)
    @Column(name = "principal_category", nullable = false)
    private TransitionCategory principalCategory;

    @Enumerated(EnumType.STRING)
    @Column(name = "verdict", nullable = false)
    private TransitionVerdict verdict;

    @Column(name = "facts_snapshot", nullable = false)
    private String factsSnapshot;

    @Column(name = "facts_hash", nullable = false)
    private String factsHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "recommendation", nullable = false)
    private PlanTransitionRecommendation recommendation;

    @Column(name = "recommendation_reason", nullable = false)
    private String recommendationReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision", nullable = false)
    private PlanTransitionDecision decision;

    @Column(name = "decided_by_id")
    private Long decidedById;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @Column(name = "decision_reason")
    private String decisionReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "result")
    private PlanTransitionResult result;

    public static PlanTransitionCandidate previewed(Long batchId, Long programEnrollmentId,
                                                    Set<TransitionCategory> categories,
                                                    TransitionCategory principalCategory, TransitionVerdict verdict,
                                                    String factsSnapshot, String factsHash,
                                                    PlanTransitionRecommendation recommendation,
                                                    String recommendationReason) {
        PlanTransitionCandidate candidate = new PlanTransitionCandidate();
        candidate.batchId = batchId;
        candidate.programEnrollmentId = programEnrollmentId;
        candidate.categories = EnumSet.copyOf(categories);
        candidate.principalCategory = principalCategory;
        candidate.verdict = verdict;
        candidate.factsSnapshot = factsSnapshot;
        candidate.factsHash = factsHash;
        candidate.recommendation = recommendation;
        candidate.recommendationReason = recommendationReason;
        candidate.decision = PlanTransitionDecision.PENDING;
        return candidate;
    }

    public boolean decide(PlanTransitionDecision newDecision, String reason, Long deciderId, LocalDateTime now) {
        if (!admits(newDecision)) {
            throw new PlanTransitionCandidateBlockedException(id);
        }
        if (reason == null && !followsRecommendation(newDecision)) {
            throw new PlanTransitionDecisionReasonRequiredException(id);
        }
        if (decision == newDecision && Objects.equals(decisionReason, reason)) {
            return false;
        }
        decision = newDecision;
        decisionReason = reason;
        decidedById = deciderId;
        decidedAt = now;
        return true;
    }

    public boolean admits(PlanTransitionDecision newDecision) {
        return result != PlanTransitionResult.APPLIED
                && (newDecision != PlanTransitionDecision.APPLY || verdict != TransitionVerdict.BLOCKED);
    }

    public boolean isAwaitingApplication() {
        return decision == PlanTransitionDecision.APPLY && result != PlanTransitionResult.APPLIED;
    }

    public void markApplied() {
        result = PlanTransitionResult.APPLIED;
    }

    public void markFailed() {
        result = PlanTransitionResult.FAILED;
    }

    public void markStale() {
        result = PlanTransitionResult.SKIPPED_STALE;
        decision = PlanTransitionDecision.PENDING;
        decisionReason = null;
        decidedById = null;
        decidedAt = null;
    }

    public void carryDecisionFrom(PlanTransitionCandidate previous) {
        if (previous.decision == PlanTransitionDecision.PENDING || !factsHash.equals(previous.factsHash)
                || !admits(previous.decision)
                || (previous.decisionReason == null && !followsRecommendation(previous.decision))) {
            return;
        }
        decision = previous.decision;
        decisionReason = previous.decisionReason;
        decidedById = previous.decidedById;
        decidedAt = previous.decidedAt;
    }

    private boolean followsRecommendation(PlanTransitionDecision newDecision) {
        return newDecision.name().equals(recommendation.name());
    }
}

package com.red_escuela.backend.evaluation.policy;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.FinalGradeType;
import com.red_escuela.backend.evaluation.domain.CourseworkOutcome;
import com.red_escuela.backend.evaluation.domain.ApprovalRequirement;
import com.red_escuela.backend.evaluation.domain.RequirementGatedOutcome;
import com.red_escuela.backend.evaluation.domain.UnmetApprovalRequirements;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.GradeRoundingRule;

import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class PromotionPolicy {

    public Optional<CourseworkOutcome> promoteByExamGrades(
            EvaluationScheme scheme, List<GradeItem> exams, boolean allCourseworkLoaded, int examCountExpected,
            GradeRoundingRule rounding) {
        if (!allCourseworkLoaded || examCountExpected == 0 || scheme.getPromotionMinGrade() == null) {
            return Optional.empty();
        }
        if (!CourseworkGrades.allApprovedIndividually(exams, scheme.getPromotionMinGrade())) {
            return Optional.empty();
        }
        Grade average = Grade.average(exams.stream().map(GradeItem::getScore).toList(), rounding).orElseThrow();
        return Optional.of(new CourseworkOutcome(EnrollmentStatus.APPROVED, average, FinalGradeType.PROMOTION));
    }

    public Optional<CourseworkOutcome> decideByExamGrades(
            EvaluationScheme scheme, List<GradeItem> exams, List<GradeItem> items, GradeRoundingRule rounding) {
        if (scheme.getMinApprovalGrade() == null) {
            return Optional.empty();
        }
        boolean examsApproved = exams.isEmpty()
                || !CourseworkGrades.examsJudgedIndividually(scheme.getAggregationMethod())
                || CourseworkGrades.allApprovedIndividually(exams, scheme.getMinApprovalGrade());
        return CourseworkGrades.aggregate(scheme.getAggregationMethod(), items, rounding)
                .map(aggregate -> examsApproved && aggregate.meets(scheme.getMinApprovalGrade())
                        ? new CourseworkOutcome(EnrollmentStatus.APPROVED, aggregate, FinalGradeType.PROMOTION)
                        : new CourseworkOutcome(EnrollmentStatus.FAILED, null, null));
    }

    public RequirementGatedOutcome restrictPromotionWhenPrerequisitesUnmet(
            Optional<CourseworkOutcome> outcome, BooleanSupplier prerequisitesMet) {
        if (outcome.isEmpty() || !isPromotion(outcome.get()) || prerequisitesMet.getAsBoolean()) {
            return RequirementGatedOutcome.unchanged(outcome);
        }
        return RequirementGatedOutcome.restrictedToFinal(
                new CourseworkOutcome(EnrollmentStatus.REGULAR, null, null), UnmetApprovalRequirements.of(List.of(ApprovalRequirement.PREREQUISITES)));
    }

    public RequirementGatedOutcome holdApprovalUntilRequirementsMet(
            Optional<CourseworkOutcome> outcome, Supplier<UnmetApprovalRequirements> unmetRequirements) {
        if (outcome.isEmpty() || outcome.get().status() != EnrollmentStatus.APPROVED) {
            return RequirementGatedOutcome.unchanged(outcome);
        }
        UnmetApprovalRequirements pendingRequirements = unmetRequirements.get();
        if (pendingRequirements.isEmpty()) {
            return RequirementGatedOutcome.unchanged(outcome);
        }
        return RequirementGatedOutcome.restrictedToFinal(new CourseworkOutcome(EnrollmentStatus.REGULAR, null, null), pendingRequirements);
    }

    public Optional<CourseworkOutcome> discardExpiredPromotion(Optional<CourseworkOutcome> calculated, boolean promotionExpired) {
        if (!promotionExpired || calculated.filter(CourseworkOutcome::isPromotion).isEmpty()) {
            return calculated;
        }
        return Optional.of(new CourseworkOutcome(EnrollmentStatus.REGULAR, null, null));
    }

    public Optional<CourseworkOutcome> keepPromotionAwaitingRequirements(
            Optional<CourseworkOutcome> calculated, RequirementGatedOutcome gated) {
        boolean awaitingRequirements = !gated.pendingRequirements().isEmpty();
        Optional<CourseworkOutcome> promotion = calculated.filter(CourseworkOutcome::isPromotion);
        if (!awaitingRequirements || promotion.isEmpty()) {
            return gated.outcome();
        }
        return Optional.of(new CourseworkOutcome(
                EnrollmentStatus.APPROVAL_PENDING, promotion.get().finalScore(), FinalGradeType.PROMOTION));
    }

    private static boolean isPromotion(CourseworkOutcome outcome) {
        return outcome.status() == EnrollmentStatus.APPROVED && outcome.finalGradeType() == FinalGradeType.PROMOTION;
    }
}

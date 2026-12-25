package com.red_escuela.backend.evaluation.policy;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.FinalGradeType;
import com.red_escuela.backend.evaluation.domain.CourseworkOutcome;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.shared.domain.GradeRoundingRule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class CourseworkOutcomeCalculator {

    private final PromotionPolicy promotionPolicy = new PromotionPolicy();
    private final RegularityPolicy regularityPolicy = new RegularityPolicy();

    public PromotionPolicy promotionPolicy() {
        return promotionPolicy;
    }

    public RegularityPolicy regularityPolicy() {
        return regularityPolicy;
    }

    public static boolean isRebuildable(EnrollmentStatus status, FinalGradeType finalGradeType) {
        return status == EnrollmentStatus.FAILED
                || (status == EnrollmentStatus.APPROVAL_PENDING && finalGradeType != FinalGradeType.FINAL_EXAM)
                || (status == EnrollmentStatus.APPROVED && finalGradeType == FinalGradeType.PROMOTION);
    }

    public static boolean isCalculable(EnrollmentStatus status) {
        return status == EnrollmentStatus.ENROLLED
                || status == EnrollmentStatus.IN_PROGRESS
                || status == EnrollmentStatus.REGULAR;
    }

    public Optional<CourseworkOutcome> calculate(
            EvaluationScheme scheme, int courseworkCountExpected, List<GradeItem> items, EnrollmentStatus currentStatus,
            Integer maxFinalExamAttempts, GradeRoundingRule rounding) {
        if (!isCalculable(currentStatus)) {
            return Optional.empty();
        }

        List<GradeItem> exams = items.stream().filter(i -> i.getType() == GradeItemType.EXAM).toList();
        List<GradeItem> coursework = items.stream().filter(i -> i.getType() == GradeItemType.TP).toList();
        List<GradeItem> finals = items.stream().filter(i -> i.getType() == GradeItemType.FINAL).toList();
        GradeItem lastFinal = finals.stream()
                .max(Comparator.comparing(i -> i.getSequenceNumber() == null ? 0 : i.getSequenceNumber()))
                .orElse(null);

        int examCountExpected = scheme.getExamCountExpected() == null ? 0 : scheme.getExamCountExpected();
        int expectedCount = examCountExpected + courseworkCountExpected;
        boolean allCourseworkLoaded = expectedCount > 0 && (exams.size() + coursework.size()) >= expectedCount;

        if (regularityPolicy.failsCourseworkRequirement(scheme, coursework, allCourseworkLoaded, courseworkCountExpected)) {
            return Optional.of(new CourseworkOutcome(EnrollmentStatus.FAILED, null, null));
        }

        if (!Boolean.TRUE.equals(scheme.getHasFinal())) {
            return calculateWithoutFinal(scheme, exams, coursework, allCourseworkLoaded, rounding);
        }

        Optional<CourseworkOutcome> promotion =
                promotionPolicy.promoteByExamGrades(scheme, exams, allCourseworkLoaded, examCountExpected, rounding);
        if (promotion.isPresent()) {
            return promotion;
        }

        return regularityPolicy.evaluateWithFinal(
                scheme, exams, allCourseworkLoaded, lastFinal, finals.size(), currentStatus, maxFinalExamAttempts, rounding);
    }

    private Optional<CourseworkOutcome> calculateWithoutFinal(
            EvaluationScheme scheme, List<GradeItem> exams, List<GradeItem> coursework, boolean allCourseworkLoaded,
            GradeRoundingRule rounding) {
        if (!allCourseworkLoaded) {
            return Optional.empty();
        }
        List<GradeItem> all = new ArrayList<>(exams);
        all.addAll(coursework);
        return promotionPolicy.decideByExamGrades(scheme, exams, all, rounding);
    }
}

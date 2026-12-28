package com.red_escuela.backend.evaluation.policy;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.FinalGradeType;
import com.red_escuela.backend.evaluation.domain.CourseworkOutcome;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradeAggregationMethod;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.GradeRoundingRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class IndividualExamGradesCasesTest {

    private final CourseworkOutcomeCalculator calculator = new CourseworkOutcomeCalculator();

    private static Grade grade(String value) {
        return Grade.of(new BigDecimal(value));
    }

    private static GradeItem item(GradeItemType type, int sequence, String score) {
        GradeItem item = new GradeItem();
        item.setType(type);
        item.setSequenceNumber(sequence);
        item.setScore(grade(score));
        return item;
    }

    private static EvaluationScheme promotional(int exams) {
        EvaluationScheme scheme = new EvaluationScheme();
        scheme.setExamCountExpected(exams);
        scheme.setHasFinal(true);
        scheme.setAggregationMethod(GradeAggregationMethod.SIMPLE_AVERAGE);
        scheme.setMinRegularGrade(grade("4"));
        scheme.setMinApprovalGrade(grade("6"));
        scheme.setPromotionMinGrade(grade("7"));
        return scheme;
    }

    private static EvaluationScheme mandatoryFinal(int exams) {
        EvaluationScheme scheme = promotional(exams);
        scheme.setPromotionMinGrade(null);
        return scheme;
    }

    private static EvaluationScheme withoutFinal(int exams) {
        EvaluationScheme scheme = promotional(exams);
        scheme.setHasFinal(false);
        scheme.setPromotionMinGrade(null);
        scheme.setMinRegularGrade(grade("6"));
        return scheme;
    }

    private Optional<CourseworkOutcome> calculate(EvaluationScheme scheme, String finalScore, String... exams) {
        List<GradeItem> items = new ArrayList<>();
        for (int i = 0; i < exams.length; i++) {
            items.add(item(GradeItemType.EXAM, i + 1, exams[i]));
        }
        if (finalScore != null) {
            items.add(item(GradeItemType.FINAL, 1, finalScore));
        }
        return calculator.calculate(scheme, 0, items, EnrollmentStatus.IN_PROGRESS, 3, GradeRoundingRule.UNROUNDED);
    }

    private static CourseworkOutcome approvedBy(String score, FinalGradeType type) {
        return new CourseworkOutcome(EnrollmentStatus.APPROVED, grade(score), type);
    }

    private static final CourseworkOutcome REGULAR = new CourseworkOutcome(EnrollmentStatus.REGULAR, null, null);
    private static final CourseworkOutcome FAILED = new CourseworkOutcome(EnrollmentStatus.FAILED, null, null);

    @Test
    void promotionalTwoExamsBothAtPromotionGradePromoteWithTheAverage() {
        assertThat(calculate(promotional(2), null, "8", "9")).contains(approvedBy("8.5", FinalGradeType.PROMOTION));
        assertThat(calculate(promotional(2), null, "7", "7")).contains(approvedBy("7", FinalGradeType.PROMOTION));
    }

    @Test
    void promotionalTwoExamsOneBelowPromotionAndBothAtRegularGoToFinal() {
        assertThat(calculate(promotional(2), null, "9", "6")).contains(REGULAR);
        assertThat(calculate(promotional(2), null, "4", "4")).contains(REGULAR);
    }

    @Test
    void promotionalTwoExamsOneBelowRegularFailsEvenWithAPassingAverage() {
        assertThat(calculate(promotional(2), null, "3", "10")).contains(FAILED);
        assertThat(calculate(promotional(2), null, "3", "3")).contains(FAILED);
    }

    @Test
    void promotionalWithOnlyOneExamLoadedStaysUndecided() {
        assertThat(calculate(promotional(2), null, "8")).isEmpty();
    }

    @Test
    void promotionalStudentWhoPassesTheFinalIsApprovedWithTheFinalScore() {
        assertThat(calculate(promotional(2), "7", "9", "6")).contains(approvedBy("7", FinalGradeType.FINAL_EXAM));
    }

    @Test
    void mandatoryFinalHighExamsStillGoToFinalAndApproveWithTheFinalScore() {
        assertThat(calculate(mandatoryFinal(2), null, "9", "9")).contains(REGULAR);
        assertThat(calculate(mandatoryFinal(2), "8", "9", "9")).contains(approvedBy("8", FinalGradeType.FINAL_EXAM));
    }

    @Test
    void mandatoryFinalOneExamBelowRegularFails() {
        assertThat(calculate(mandatoryFinal(2), null, "9", "3")).contains(FAILED);
    }

    @Test
    void mandatoryFinalBelowTheApprovalGradeDoesNotApproveButKeepsTheStudentRegular() {
        assertThat(calculate(mandatoryFinal(2), "5", "5", "4")).contains(REGULAR);
    }

    @Test
    void promotionalFourExamsAllAtPromotionGradePromoteWithTheAverage() {
        assertThat(calculate(promotional(4), null, "7", "8", "9", "10")).contains(approvedBy("8.5", FinalGradeType.PROMOTION));
    }

    @Test
    void promotionalFourExamsOneBelowPromotionGoToFinalAndOneBelowRegularFails() {
        assertThat(calculate(promotional(4), null, "10", "10", "10", "6")).contains(REGULAR);
        assertThat(calculate(promotional(4), null, "4", "4", "4", "4")).contains(REGULAR);
        assertThat(calculate(promotional(4), null, "9", "9", "9", "3")).contains(FAILED);
    }

    @Test
    void mandatoryFinalFourExamsGoToFinalAndApproveWithTheFinalScore() {
        assertThat(calculate(mandatoryFinal(4), "6", "8", "8", "8", "8")).contains(approvedBy("6", FinalGradeType.FINAL_EXAM));
        assertThat(calculate(mandatoryFinal(4), null, "5", "5", "2", "5")).contains(FAILED);
    }

    @Test
    void withoutFinalEveryExamAtTheApprovalGradeApprovesWithTheAverage() {
        assertThat(calculate(withoutFinal(2), null, "6", "7")).contains(approvedBy("6.5", FinalGradeType.PROMOTION));
        assertThat(calculate(withoutFinal(4), null, "6", "6", "7", "8")).contains(approvedBy("6.75", FinalGradeType.PROMOTION));
    }

    @Test
    void withoutFinalOneExamBelowTheApprovalGradeFailsEvenWithAPassingAverage() {
        assertThat(calculate(withoutFinal(2), null, "5", "9")).contains(FAILED);
        assertThat(calculate(withoutFinal(4), null, "6", "6", "5", "8")).contains(FAILED);
    }
}

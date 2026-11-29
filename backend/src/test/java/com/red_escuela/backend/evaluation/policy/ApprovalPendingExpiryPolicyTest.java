package com.red_escuela.backend.evaluation.policy;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.FinalGradeType;
import com.red_escuela.backend.evaluation.domain.CourseworkOutcome;
import com.red_escuela.backend.shared.domain.Grade;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ApprovalPendingExpiryPolicyTest {

    private final ApprovalPendingExpiryPolicy expiryPolicy = new ApprovalPendingExpiryPolicy();
    private final PromotionPolicy promotionPolicy = new PromotionPolicy();

    private static CourseworkOutcome promotion() {
        return new CourseworkOutcome(EnrollmentStatus.APPROVED, Grade.of(new BigDecimal("8.0")), FinalGradeType.PROMOTION);
    }

    @Test
    void givenFiveYears_whenToday_thenCutoffIsFiveYearsBack() {
        LocalDate cutoff = expiryPolicy.gradedBeforeWhichPromotionExpires(LocalDate.of(2031, 6, 15), 5);

        assertThat(cutoff).isEqualTo(LocalDate.of(2026, 6, 15));
    }

    @Test
    void givenLeapDayGrade_whenFiveYearsPass_thenCutoffFallsOnTheLastDayOfFebruary() {
        LocalDate cutoff = expiryPolicy.gradedBeforeWhichPromotionExpires(LocalDate.of(2029, 2, 28), 1);

        assertThat(cutoff).isEqualTo(LocalDate.of(2028, 2, 28));
    }

    @Test
    void givenExpiredPromotion_whenPromotionIsCalculated_thenOutcomeFallsBackToRegular() {
        Optional<CourseworkOutcome> outcome = promotionPolicy.discardExpiredPromotion(Optional.of(promotion()), true);

        assertThat(outcome).contains(new CourseworkOutcome(EnrollmentStatus.REGULAR, null, null));
    }

    @Test
    void givenUnexpiredPromotion_whenPromotionIsCalculated_thenOutcomeIsKept() {
        Optional<CourseworkOutcome> outcome = promotionPolicy.discardExpiredPromotion(Optional.of(promotion()), false);

        assertThat(outcome).contains(promotion());
    }

    @Test
    void givenExpiredPromotion_whenOutcomeIsNotAPromotion_thenOutcomeIsKept() {
        CourseworkOutcome finalExam = new CourseworkOutcome(EnrollmentStatus.APPROVED, Grade.of(new BigDecimal("7.0")), FinalGradeType.FINAL_EXAM);

        assertThat(promotionPolicy.discardExpiredPromotion(Optional.of(finalExam), true)).contains(finalExam);
        assertThat(promotionPolicy.discardExpiredPromotion(Optional.empty(), true)).isEmpty();
    }
}

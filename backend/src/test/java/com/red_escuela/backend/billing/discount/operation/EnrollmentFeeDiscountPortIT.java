package com.red_escuela.backend.billing.discount.operation;

import com.red_escuela.backend.billing.discount.domain.StudentDiscount;
import com.red_escuela.backend.billing.discount.domain.StudentDiscountStatus;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.module.DiscountEnrollmentKind;
import com.red_escuela.backend.shared.module.DiscountGrantOutcome;
import com.red_escuela.backend.shared.module.DiscountGrantPort;
import com.red_escuela.backend.shared.module.DiscountTerms;
import com.red_escuela.backend.shared.module.EnrollmentFeeDiscountGrantRequest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-073")
@Tag("D-284")
@Tag("D-295")
@Tag("D-303")
@Tag("D-384")
@Tag("D-402")
@Tag("D-405")
class EnrollmentFeeDiscountPortIT extends AbstractStudentDiscountIssuingIT {
    private static final YearMonth MARCH = YearMonth.of(2027, 3);

    @Autowired
    private DiscountGrantPort grantPort;

    private EnrollmentFeeDiscountGrantRequest requestOf(String points) {
        return new EnrollmentFeeDiscountGrantRequest(DiscountEnrollmentKind.PROGRAM, learner.programEnrollmentId(),
                DiscountTerms.ofPercentage(Percentage.ofPoints(new BigDecimal(points))), MARCH, "Descuento de ingreso acordado en el CRM");
    }

    private Long grantedIdOf(DiscountGrantOutcome outcome) {
        assertThat(outcome).isInstanceOf(DiscountGrantOutcome.Granted.class);
        return ((DiscountGrantOutcome.Granted) outcome).studentDiscountId();
    }

    private String rejectionCodeOf(DiscountGrantOutcome outcome) {
        assertThat(outcome).isInstanceOf(DiscountGrantOutcome.Rejected.class);
        return ((DiscountGrantOutcome.Rejected) outcome).code();
    }

    private Long issueEnrollmentFee(boolean entry) {
        today(LocalDate.of(2027, 3, 1));
        return issue(enrollmentFeeOf(learner, 1, MARCH, entry));
    }

    private long liveDiscountsOfLearner() {
        return discountRepository.findByProgramEnrollmentIdAndStatus(learner.programEnrollmentId(), StudentDiscountStatus.ACTIVE).size();
    }

    @Test
    void anEntryDiscountGrantedByTheDirectorShowsUpOnTheNextEnrollmentFee() {
        useCohortLearner(Percentage.ofPoints(BigDecimal.ZERO));
        authenticateAs(director);

        Long discountId = grantedIdOf(grantPort.grantEnrollmentFeeDiscount(requestOf("30")));
        issueEnrollmentFee(false);

        Map<String, Object> fee = onlyDiscountOn(FeeType.ENROLLMENT_FEE, MARCH);
        assertThat(fee.get("student_discount_id")).isEqualTo(discountId);
        assertThat(fee.get("discount_type")).isEqualTo("INDIVIDUAL");
        assertThat(amount(fee.get("discount_amount"))).isEqualByComparingTo("15000.00");
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    void grantingTheSameEntryDiscountTwiceReturnsTheExistingOneAndCreatesNothingNew() {
        useCohortLearner(Percentage.ofPoints(BigDecimal.ZERO));
        authenticateAs(director);
        Long discountId = grantedIdOf(grantPort.grantEnrollmentFeeDiscount(requestOf("30")));

        DiscountGrantOutcome replay = grantPort.grantEnrollmentFeeDiscount(requestOf("30"));

        assertThat(replay).isEqualTo(new DiscountGrantOutcome.AlreadyGranted(discountId));
        assertThat(liveDiscountsOfLearner()).isEqualTo(1L);
    }

    @Test
    void aRevokedEntryDiscountNoLongerReachesTheEnrollmentFee() {
        useCohortLearner(Percentage.ofPoints(BigDecimal.ZERO));
        authenticateAs(director);
        Long discountId = grantedIdOf(grantPort.grantEnrollmentFeeDiscount(requestOf("30")));

        StudentDiscount revoked = revokeAsDirector(discountId, "El acuerdo comercial se cayó");
        issueEnrollmentFee(false);

        assertThat(revoked.getStatus()).isEqualTo(StudentDiscountStatus.REVOKED);
        assertThat(discountsOn(FeeType.ENROLLMENT_FEE, MARCH)).isEmpty();
        assertThat(discountRowsOf(discountId)).isZero();
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    void anEntryDiscountProposedByAnAdministrativeWaitsForTheDirectorAndAppliesNothingMeanwhile() {
        useCohortLearner(Percentage.ofPoints(BigDecimal.ZERO));
        today(LocalDate.of(2027, 2, 15));
        authenticateAs(administrative);

        DiscountGrantOutcome outcome = grantPort.grantEnrollmentFeeDiscount(requestOf("30"));
        issueEnrollmentFee(false);

        assertThat(outcome).isInstanceOf(DiscountGrantOutcome.AwaitingAuthorization.class);
        assertThat(liveDiscountsOfLearner()).isZero();
        assertThat(discountsOn(FeeType.ENROLLMENT_FEE, MARCH)).isEmpty();
    }

    @Test
    void anEntryDiscountIsRejectedOnceTheEnrollmentFeeOfThatLectiveYearIsIssued() {
        useCohortLearner(Percentage.ofPoints(BigDecimal.ZERO));
        authenticateAs(director);
        issueEnrollmentFee(false);

        DiscountGrantOutcome outcome = grantPort.grantEnrollmentFeeDiscount(requestOf("30"));

        assertThat(rejectionCodeOf(outcome)).isEqualTo("ENROLLMENT_FEE_ALREADY_ISSUED");
        assertThat(liveDiscountsOfLearner()).isZero();
    }

    @Test
    void aDifferentEntryDiscountOnTheSameLectiveYearIsRejectedAsAnOverlapAndTheFirstStays() {
        useCohortLearner(Percentage.ofPoints(BigDecimal.ZERO));
        authenticateAs(director);
        grantedIdOf(grantPort.grantEnrollmentFeeDiscount(requestOf("30")));

        DiscountGrantOutcome outcome = grantPort.grantEnrollmentFeeDiscount(requestOf("50"));

        assertThat(rejectionCodeOf(outcome)).isEqualTo("STUDENT_DISCOUNT_OVERLAP");
        assertThat(liveDiscountsOfLearner()).isEqualTo(1L);
    }

    @Test
    void anUnknownEnrollmentIsRejected() {
        authenticateAs(director);
        EnrollmentFeeDiscountGrantRequest unknown = new EnrollmentFeeDiscountGrantRequest(DiscountEnrollmentKind.PROGRAM, -1L,
                DiscountTerms.ofPercentage(Percentage.ofPoints(new BigDecimal("30"))), MARCH, "Inexistente");

        assertThat(rejectionCodeOf(grantPort.grantEnrollmentFeeDiscount(unknown))).isEqualTo("ENROLLMENT_NOT_FOUND");
    }

    @Test
    void theHigherCohortEntryDiscountWinsOverTheGrantedOneWithoutAccumulatingAndTheGrantedOneIsLostForTheYear() {
        useCohortLearner(Percentage.ofPoints(new BigDecimal("80")));
        authenticateAs(director);
        Long discountId = grantedIdOf(grantPort.grantEnrollmentFeeDiscount(requestOf("30")));

        issueEnrollmentFee(true);

        Map<String, Object> fee = onlyDiscountOn(FeeType.ENROLLMENT_FEE, MARCH);
        assertThat(fee.get("discount_type")).isEqualTo("COHORT_ENTRY");
        assertThat(amount(fee.get("discount_amount"))).isEqualByComparingTo("40000.00");
        assertThat(discountRowsOf(discountId)).isZero();
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    void theHigherGrantedDiscountWinsOverTheCohortEntryDiscountWithoutAccumulating() {
        useCohortLearner(Percentage.ofPoints(new BigDecimal("10")));
        authenticateAs(director);
        Long discountId = grantedIdOf(grantPort.grantEnrollmentFeeDiscount(requestOf("30")));

        issueEnrollmentFee(true);

        Map<String, Object> fee = onlyDiscountOn(FeeType.ENROLLMENT_FEE, MARCH);
        assertThat(fee.get("student_discount_id")).isEqualTo(discountId);
        assertThat(fee.get("discount_type")).isEqualTo("INDIVIDUAL");
        assertThat(amount(fee.get("discount_amount"))).isEqualByComparingTo("15000.00");
        invariants.assertAllBillingInvariantsHold();
    }
}

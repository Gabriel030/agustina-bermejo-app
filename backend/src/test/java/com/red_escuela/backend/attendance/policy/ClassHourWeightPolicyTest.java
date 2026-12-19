package com.red_escuela.backend.attendance.policy;

import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

class ClassHourWeightPolicyTest {

    private final ClassHourWeightPolicy policy = new ClassHourWeightPolicy();

    @Test
    void aTwoHourClassWeighsTwiceAsMuchAsAOneHourClass() {
        var two = policy.weightOf(LocalTime.of(8, 0), LocalTime.of(10, 0), 60).orElseThrow();
        var one = policy.weightOf(LocalTime.of(10, 0), LocalTime.of(11, 0), 60).orElseThrow();

        assertThat(two).isEqualByComparingTo(one.multiply(java.math.BigDecimal.valueOf(2)));
    }

    @Test
    void weightsAreExactFractionsWithTwoDecimals() {
        assertThat(policy.weightOf(LocalTime.of(8, 0), LocalTime.of(9, 0), 45).orElseThrow()).isEqualByComparingTo("1.33");
        assertThat(policy.weightOf(LocalTime.of(8, 0), LocalTime.of(9, 30), 45).orElseThrow()).isEqualByComparingTo("2.00");
    }

    @Test
    void aClassWithoutScheduleHasNoComputedWeightAndFallsBackToOne() {
        assertThat(policy.weightOf(null, null, 60)).isEmpty();
        assertThat(policy.weightOf(LocalTime.of(9, 0), LocalTime.of(9, 0), 60)).isEmpty();
        assertThat(policy.unscheduledWeight()).isEqualByComparingTo("1");
    }
}

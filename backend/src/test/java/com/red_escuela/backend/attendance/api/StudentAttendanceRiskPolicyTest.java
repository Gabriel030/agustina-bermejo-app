package com.red_escuela.backend.attendance.api;

import com.red_escuela.backend.identity.api.StudentAttendanceRisk;
import com.red_escuela.backend.shared.domain.Percentage;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class StudentAttendanceRiskPolicyTest {

    private static final Percentage EIGHTY = Percentage.ofPoints(BigDecimal.valueOf(80));
    private static final Percentage MAX = Percentage.ofPoints(BigDecimal.valueOf(25));

    private AttendanceStanding standing(long held, long absences, Percentage max) {
        Percentage absencePercent = Percentage.ratio(absences, held).orElse(null);
        boolean exceeds = max != null && absencePercent != null && absencePercent.exceeds(max);
        return new AttendanceStanding(held, held - absences, absences, 0, absencePercent, null, max, exceeds, null, null);
    }

    @Test
    void exactlyEightyPercentOfAllowedAbsencesIsNearLimit() {
        assertThat(StudentAttendanceRiskPolicy.classify(standing(100, 20, MAX), EIGHTY)).isEqualTo(StudentAttendanceRisk.NEAR_LIMIT);
    }

    @Test
    void justBelowEightyPercentOfAllowedAbsencesIsNone() {
        assertThat(StudentAttendanceRiskPolicy.classify(standing(100, 19, MAX), EIGHTY)).isEqualTo(StudentAttendanceRisk.NONE);
    }

    @Test
    void exactlyTheLimitIsStillNearLimitNotFree() {
        assertThat(StudentAttendanceRiskPolicy.classify(standing(100, 25, MAX), EIGHTY)).isEqualTo(StudentAttendanceRisk.NEAR_LIMIT);
    }

    @Test
    void aboveTheLimitIsFree() {
        assertThat(StudentAttendanceRiskPolicy.classify(standing(100, 26, MAX), EIGHTY)).isEqualTo(StudentAttendanceRisk.FREE);
    }

    @Test
    void noClassesHeldIsNone() {
        assertThat(StudentAttendanceRiskPolicy.classify(standing(0, 0, MAX), EIGHTY)).isEqualTo(StudentAttendanceRisk.NONE);
    }

    @Test
    void withoutAbsencesIsNoneEvenWithZeroLimit() {
        assertThat(StudentAttendanceRiskPolicy.classify(standing(10, 0, Percentage.ofPoints(BigDecimal.ZERO)), EIGHTY)).isEqualTo(StudentAttendanceRisk.NONE);
    }

    @Test
    void missingLimitIsNone() {
        assertThat(StudentAttendanceRiskPolicy.classify(standing(10, 9, null), EIGHTY)).isEqualTo(StudentAttendanceRisk.NONE);
    }

    @Test
    void lowerThresholdMarksNearLimitEarlier() {
        Percentage half = Percentage.ofPoints(BigDecimal.valueOf(50));
        assertThat(StudentAttendanceRiskPolicy.classify(standing(100, 13, MAX), half)).isEqualTo(StudentAttendanceRisk.NEAR_LIMIT);
        assertThat(StudentAttendanceRiskPolicy.classify(standing(100, 12, MAX), half)).isEqualTo(StudentAttendanceRisk.NONE);
    }

    @Test
    void thresholdOfOneHundredPercentOnlyMarksTheExactLimit() {
        Percentage all = Percentage.ofPoints(BigDecimal.valueOf(100));
        assertThat(StudentAttendanceRiskPolicy.classify(standing(100, 24, MAX), all)).isEqualTo(StudentAttendanceRisk.NONE);
        assertThat(StudentAttendanceRiskPolicy.classify(standing(100, 25, MAX), all)).isEqualTo(StudentAttendanceRisk.NEAR_LIMIT);
    }

    @Test
    void worstKeepsTheMostSevereLevel() {
        assertThat(StudentAttendanceRiskPolicy.worst(StudentAttendanceRisk.NONE, StudentAttendanceRisk.FREE)).isEqualTo(StudentAttendanceRisk.FREE);
        assertThat(StudentAttendanceRiskPolicy.worst(StudentAttendanceRisk.FREE, StudentAttendanceRisk.NEAR_LIMIT)).isEqualTo(StudentAttendanceRisk.FREE);
    }
}

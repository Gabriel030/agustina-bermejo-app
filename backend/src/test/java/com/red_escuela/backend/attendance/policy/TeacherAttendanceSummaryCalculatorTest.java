package com.red_escuela.backend.attendance.policy;

import com.red_escuela.backend.attendance.domain.TeacherAttendanceStatus;
import com.red_escuela.backend.attendance.policy.TeacherAttendanceSummaryCalculator.Slot;
import com.red_escuela.backend.attendance.policy.TeacherAttendanceSummaryCalculator.Summary;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TeacherAttendanceSummaryCalculatorTest {

    private final TeacherAttendanceSummaryCalculator calculator = new TeacherAttendanceSummaryCalculator();

    @Test
    void withoutRecordsEverythingIsZeroAndPercentagesAreUndefined() {
        Summary summary = calculator.summarize(List.of());

        assertThat(summary.recordedClasses()).isZero();
        assertThat(summary.scheduledHours()).isEqualByComparingTo("0");
        assertThat(summary.attendancePercent()).isNull();
        assertThat(summary.punctualityPercent()).isNull();
    }

    @Test
    void handCalculatedCaseWeighsEachClassByItsDuration() {
        Summary summary = calculator.summarize(List.of(
                new Slot(TeacherAttendanceStatus.PRESENT, 120L),
                new Slot(TeacherAttendanceStatus.LATE, 60L),
                new Slot(TeacherAttendanceStatus.ABSENT, 60L),
                new Slot(TeacherAttendanceStatus.JUSTIFIED, 60L)));

        assertThat(summary.recordedClasses()).isEqualTo(4);
        assertThat(summary.presentHours()).isEqualByComparingTo("2.00");
        assertThat(summary.lateHours()).isEqualByComparingTo("1.00");
        assertThat(summary.absentHours()).isEqualByComparingTo("1.00");
        assertThat(summary.justifiedHours()).isEqualByComparingTo("1.00");
        assertThat(summary.scheduledHours()).isEqualByComparingTo("5.00");
        assertThat(summary.attendancePercent().points()).isEqualByComparingTo("60.00");
        assertThat(summary.punctualityPercent().points()).isEqualByComparingTo("66.67");
    }

    @Test
    void classesWithoutScheduleAreReportedAndNeverGuessed() {
        Summary summary = calculator.summarize(List.of(
                new Slot(TeacherAttendanceStatus.PRESENT, 90L),
                new Slot(TeacherAttendanceStatus.ABSENT, null)));

        assertThat(summary.recordedClasses()).isEqualTo(2);
        assertThat(summary.classesWithoutSchedule()).isEqualTo(1);
        assertThat(summary.scheduledHours()).isEqualByComparingTo(new BigDecimal("1.50"));
        assertThat(summary.attendancePercent().points()).isEqualByComparingTo("100.00");
    }

    @Test
    void onlyAbsentHoursGiveZeroAttendanceAndUndefinedPunctuality() {
        Summary summary = calculator.summarize(List.of(new Slot(TeacherAttendanceStatus.ABSENT, 60L)));

        assertThat(summary.attendancePercent().points()).isEqualByComparingTo("0.00");
        assertThat(summary.punctualityPercent()).isNull();
    }
}

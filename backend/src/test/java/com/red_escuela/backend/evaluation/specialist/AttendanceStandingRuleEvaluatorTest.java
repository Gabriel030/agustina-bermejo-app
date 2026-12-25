package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.attendance.api.AttendanceStanding;
import com.red_escuela.backend.attendance.api.AttendanceStandingReader;
import com.red_escuela.backend.attendance.repository.AttendanceRepository;
import com.red_escuela.backend.attendance.repository.EnrollmentAttendanceCounts;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.rules.AttendanceEvaluation;
import com.red_escuela.backend.evaluation.rules.RuleOutcome;
import com.red_escuela.backend.shared.domain.Percentage;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AttendanceStandingRuleEvaluatorTest {

    private final AttendanceRepository attendanceRepository = mock(AttendanceRepository.class);
    private final SectionEnrollmentFinder sectionEnrollmentFinder = mock(SectionEnrollmentFinder.class);
    private final AttendanceStandingReader reader = new AttendanceStandingReader(attendanceRepository, sectionEnrollmentFinder);
    private final AttendanceStandingRuleEvaluator evaluator = new AttendanceStandingRuleEvaluator();

    @ParameterizedTest
    @CsvSource({
            "8, 6, 2, 0, 25",
            "8, 5, 3, 0, 25",
            "8, 5, 3, 1, 25",
            "100, 75, 25, 0, 25",
            "100, 74, 26, 0, 25",
            "8, 8, 0, 0, 0",
            "8, 7, 1, 0, 0",
            "7, 2, 5, 0, 50",
            "7, 2, 5, 1, 50"
    })
    void givenAnyStandingWithALimit_whenEvaluatedWithTheTemplate_thenFreeMatchesTheCurrentAbsenceLimitDecision(
            long total, long present, long absences, int reinstated, int maxPoints) {
        AttendanceStanding standing = standingOf(total, present, absences, reinstated, Percentage.ofPoints(BigDecimal.valueOf(maxPoints)));

        Optional<AttendanceEvaluation> evaluation = evaluator.evaluateWithSectionLimit(standing);

        boolean free = evaluation.orElseThrow().outcome() == RuleOutcome.FREE;
        assertThat(free).isEqualTo(standing.exceedsAbsenceLimit());
    }

    @Test
    void givenAReinstatedStandingAboveTheLimit_whenEvaluatedWithTheTemplate_thenIsRegular() {
        AttendanceStanding standing = standingOf(8, 4, 4, 1, Percentage.ofPoints(BigDecimal.valueOf(25)));

        assertThat(standing.reinstated()).isTrue();
        assertThat(evaluator.evaluateWithSectionLimit(standing).orElseThrow().outcome()).isEqualTo(RuleOutcome.REGULAR);
    }

    @Test
    void givenAStandingAboveTheLimitWithoutReinstatement_whenEvaluatedWithTheTemplate_thenIsFree() {
        AttendanceStanding standing = standingOf(8, 4, 4, 0, Percentage.ofPoints(BigDecimal.valueOf(25)));

        assertThat(evaluator.evaluateWithSectionLimit(standing).orElseThrow().outcome()).isEqualTo(RuleOutcome.FREE);
    }

    @Test
    void givenASectionWithoutLimit_whenEvaluatedWithTheTemplate_thenNothingIsDecided() {
        AttendanceStanding standing = standingOf(8, 0, 8, 0, null);

        assertThat(evaluator.evaluateWithSectionLimit(standing)).isEmpty();
    }

    @Test
    void givenNoClassesHeldYet_whenEvaluatedWithTheTemplate_thenIsRegular() {
        AttendanceStanding standing = standingOf(0, 0, 0, 0, Percentage.ofPoints(BigDecimal.valueOf(25)));

        assertThat(standing.absencePercent()).isNull();
        assertThat(evaluator.evaluateWithSectionLimit(standing).orElseThrow().outcome()).isEqualTo(RuleOutcome.REGULAR);
    }

    private AttendanceStanding standingOf(long total, long present, long absences, int reinstated, Percentage max) {
        long enrollmentId = 1L;
        SubjectSectionEnrollment enrollment = mock(SubjectSectionEnrollment.class, RETURNS_DEEP_STUBS);
        when(enrollment.getId()).thenReturn(enrollmentId);
        when(enrollment.getSubjectSection().getMaxAbsenceRate()).thenReturn(max);
        when(sectionEnrollmentFinder.findProgramEnrollment(enrollmentId)).thenReturn(enrollment);
        EnrollmentAttendanceCounts counts = mock(EnrollmentAttendanceCounts.class);
        when(counts.getEnrollmentId()).thenReturn(enrollmentId);
        when(counts.getTotal()).thenReturn(total);
        when(counts.getPresent()).thenReturn(present);
        when(counts.getAbsences()).thenReturn(absences);
        when(counts.getPending()).thenReturn(0L);
        when(counts.getReinstated()).thenReturn(reinstated);
        List<EnrollmentAttendanceCounts> rows = total == 0 ? List.of() : List.of(counts);
        when(attendanceRepository.countsByProgramEnrollmentIds(eq(List.of(enrollmentId)), any(), any(), any())).thenReturn(rows);
        return reader.readProgramEnrollmentStanding(enrollmentId);
    }
}

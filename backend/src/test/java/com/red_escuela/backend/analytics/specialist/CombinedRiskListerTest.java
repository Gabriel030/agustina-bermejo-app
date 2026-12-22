package com.red_escuela.backend.analytics.specialist;

import com.red_escuela.backend.analytics.dto.CombinedRiskResponse;
import com.red_escuela.backend.analytics.dto.CombinedRiskSignal;
import com.red_escuela.backend.attendance.api.AttendanceRiskStudentFinder;
import com.red_escuela.backend.billing.api.StudentOverdueDebtQuery;
import com.red_escuela.backend.enrollment.api.StudentAcademicSignalsReader;
import com.red_escuela.backend.enrollment.api.StudentAcademicSignalsView;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CombinedRiskListerTest {

    private final StudentAcademicSignalsReader academicReader = mock(StudentAcademicSignalsReader.class);
    private final AttendanceRiskStudentFinder attendanceFinder = mock(AttendanceRiskStudentFinder.class);
    private final StudentOverdueDebtQuery overdueDebtQuery = mock(StudentOverdueDebtQuery.class);
    private final CurrentBillingModePort billingMode = mock(CurrentBillingModePort.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-18T12:00:00Z"), ZoneOffset.UTC);
    private final CombinedRiskLister lister = new CombinedRiskLister(academicReader, attendanceFinder, overdueDebtQuery, billingMode, clock);

    @BeforeEach
    void defaults() {
        when(billingMode.currentMode()).thenReturn(BillingMode.OFF);
        when(academicReader.resolveTermId(any(), any(LocalDateTime.class))).thenReturn(5L);
        when(attendanceFinder.findStudentIdsAtRisk(any(), eq(5L))).thenReturn(Set.of());
    }

    @Test
    void aStudentWithASingleSignalIsNotListed() {
        givenStudents(student(1, 0, true));

        assertThat(lister.list(null, null, 0, 20).items()).isEmpty();
    }

    @Test
    void attendanceAndFailedSubjectsTogetherListTheStudentWithBothSignals() {
        givenStudents(student(1, 2, false));
        when(attendanceFinder.findStudentIdsAtRisk(any(), eq(5L))).thenReturn(Set.of(1L));

        CombinedRiskResponse response = lister.list(null, null, 0, 20);

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).signals()).containsExactly(CombinedRiskSignal.ATTENDANCE, CombinedRiskSignal.FAILED_SUBJECTS);
    }

    @Test
    void oneFailedSubjectIsASignal() {
        givenStudents(student(1, 1, true));

        assertThat(lister.list(null, null, 0, 20).items().get(0).signals()).containsExactly(CombinedRiskSignal.FAILED_SUBJECTS, CombinedRiskSignal.NO_ACTIVITY);
    }

    @Test
    void noFailedSubjectsIsNotASignal() {
        givenStudents(student(1, 0, true));

        assertThat(lister.list(null, null, 0, 20).items()).isEmpty();
    }

    @Test
    void overdueDebtIsNeitherReadNorCountedWhileBillingIsNotFull() {
        givenStudents(student(1, 0, true));

        CombinedRiskResponse response = lister.list(null, null, 0, 20);

        assertThat(response.items()).isEmpty();
        assertThat(response.overdueSignalEvaluated()).isFalse();
        verify(overdueDebtQuery, never()).hasOverdueDebt(anyLong());
    }

    @Test
    void overdueDebtAddsASignalWhenBillingIsFull() {
        when(billingMode.currentMode()).thenReturn(BillingMode.FULL);
        when(overdueDebtQuery.hasOverdueDebt(1L)).thenReturn(true);
        givenStudents(student(1, 0, true));

        CombinedRiskResponse response = lister.list(null, null, 0, 20);

        assertThat(response.overdueSignalEvaluated()).isTrue();
        assertThat(response.items().get(0).signals()).containsExactly(CombinedRiskSignal.NO_ACTIVITY, CombinedRiskSignal.OVERDUE_DEBT);
    }

    @Test
    void overdueDebtAloneNeverListsAStudent() {
        when(billingMode.currentMode()).thenReturn(BillingMode.FULL);
        givenStudents(student(1, 0, false));

        assertThat(lister.list(null, null, 0, 20).items()).isEmpty();
        verify(overdueDebtQuery, never()).hasOverdueDebt(anyLong());
    }

    @Test
    void studentsWithMoreSignalsComeFirst() {
        when(billingMode.currentMode()).thenReturn(BillingMode.FULL);
        when(overdueDebtQuery.hasOverdueDebt(anyLong())).thenReturn(true);
        when(attendanceFinder.findStudentIdsAtRisk(any(), eq(5L))).thenReturn(Set.of(2L));
        givenStudents(student(1, 0, true), student(2, 2, true));

        assertThat(lister.list(null, null, 0, 20).items()).extracting(item -> item.studentId()).containsExactly(2L, 1L);
    }

    @Test
    void theResultIsPaged() {
        when(attendanceFinder.findStudentIdsAtRisk(any(), eq(5L))).thenReturn(Set.of(1L, 2L, 3L));
        givenStudents(student(1, 2, false), student(2, 2, false), student(3, 2, false));

        CombinedRiskResponse response = lister.list(null, null, 1, 2);

        assertThat(response.total()).isEqualTo(3);
        assertThat(response.items()).hasSize(1);
    }

    @Test
    void withoutAnyTermTheResultIsEmptyAndFlaggedAsInsufficient() {
        when(academicReader.resolveTermId(any(), any(LocalDateTime.class))).thenReturn(null);

        CombinedRiskResponse response = lister.list(null, null, 0, 20);

        assertThat(response.items()).isEmpty();
        assertThat(response.insufficientData()).isTrue();
    }

    @Test
    void importedStudentsRaiseTheFlagAndFewStudentsMakeTheDataInsufficient() {
        givenStudents(new StudentAcademicSignalsView(1, "Ana", "Pérez", "30111222", 7, "Programación", 0, false, true));

        CombinedRiskResponse response = lister.list(null, null, 0, 20);

        assertThat(response.includesImportedData()).isTrue();
        assertThat(response.insufficientData()).isTrue();
    }

    private void givenStudents(StudentAcademicSignalsView... students) {
        when(academicReader.readSignals(any(), eq(5L), any(LocalDateTime.class))).thenReturn(List.of(students));
    }

    private static StudentAcademicSignalsView student(long id, long failedSubjects, boolean noActivity) {
        return new StudentAcademicSignalsView(id, "Nombre" + id, "Apellido" + id, "3000000" + id, 7, "Programación", failedSubjects, noActivity, false);
    }
}

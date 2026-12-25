package com.red_escuela.backend.reports.specialist;

import com.red_escuela.backend.attendance.api.AttendanceStandingFinder;
import com.red_escuela.backend.attendance.api.AttendanceStandingView;
import com.red_escuela.backend.enrollment.api.StudentRosterRowView;
import com.red_escuela.backend.reports.domain.StudentCondition;
import com.red_escuela.backend.reports.domain.StudentRosterEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StudentConditionResolverTest {

    private AttendanceStandingFinder finder;
    private StudentConditionResolver resolver;

    @BeforeEach
    void setUp() {
        finder = mock(AttendanceStandingFinder.class);
        resolver = new StudentConditionResolver(finder);
    }

    private StudentRosterRowView row(long enrollmentId, boolean paused, List<Long> sections) {
        return new StudentRosterRowView(enrollmentId, enrollmentId, "Pérez", "Ana", "30111222", "C1", 2025, paused, sections);
    }

    private void standings(Map<Long, AttendanceStandingView> standings) {
        when(finder.ofProgramSectionEnrollments(anyCollection())).thenReturn(standings);
    }

    @Test
    void enrolledStudentWithoutSectionsIsRegular() {
        standings(Map.of());

        List<StudentRosterEntry> entries = resolver.entriesOf(List.of(row(1, false, List.of())));

        assertThat(entries).singleElement().extracting(StudentRosterEntry::condition).isEqualTo(StudentCondition.REGULAR);
    }

    @Test
    void enrolledStudentWithNoFreeSectionIsRegular() {
        standings(Map.of(10L, new AttendanceStandingView(true, false), 11L, new AttendanceStandingView(false, false)));

        List<StudentRosterEntry> entries = resolver.entriesOf(List.of(row(1, false, List.of(10L, 11L))));

        assertThat(entries.get(0).condition()).isEqualTo(StudentCondition.REGULAR);
    }

    @Test
    void enrolledStudentWithAFreeSectionIsNotRegular() {
        standings(Map.of(10L, new AttendanceStandingView(true, false), 11L, new AttendanceStandingView(true, true)));

        List<StudentRosterEntry> entries = resolver.entriesOf(List.of(row(1, false, List.of(10L, 11L))));

        assertThat(entries.get(0).condition()).isEqualTo(StudentCondition.NOT_REGULAR);
    }

    @Test
    void pausedStudentIsNotRegularEvenWithoutFreeSections() {
        standings(Map.of(10L, new AttendanceStandingView(true, false)));

        List<StudentRosterEntry> entries = resolver.entriesOf(List.of(row(1, true, List.of(10L))));

        assertThat(entries.get(0).condition()).isEqualTo(StudentCondition.NOT_REGULAR);
    }

    @Test
    void sectionWithoutStandingDoesNotMakeTheStudentFree() {
        standings(Map.of());

        List<StudentRosterEntry> entries = resolver.entriesOf(List.of(row(1, false, List.of(10L))));

        assertThat(entries.get(0).condition()).isEqualTo(StudentCondition.REGULAR);
    }

    @Test
    void freeSectionOfOneStudentDoesNotAffectAnother() {
        standings(Map.of(10L, new AttendanceStandingView(true, true), 20L, new AttendanceStandingView(true, false)));

        List<StudentRosterEntry> entries = resolver.entriesOf(List.of(row(1, false, List.of(10L)), row(2, false, List.of(20L))));

        assertThat(entries).extracting(StudentRosterEntry::condition)
                .containsExactly(StudentCondition.NOT_REGULAR, StudentCondition.REGULAR);
    }
}

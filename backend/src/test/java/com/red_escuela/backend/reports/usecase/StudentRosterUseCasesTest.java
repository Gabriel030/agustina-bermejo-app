package com.red_escuela.backend.reports.usecase;

import com.red_escuela.backend.attendance.api.AttendanceStandingFinder;
import com.red_escuela.backend.attendance.api.AttendanceStandingView;
import com.red_escuela.backend.enrollment.api.StudentRosterQuery;
import com.red_escuela.backend.enrollment.api.StudentRosterReader;
import com.red_escuela.backend.enrollment.api.StudentRosterRowView;
import com.red_escuela.backend.reports.dto.RegularNotAttendingResponse;
import com.red_escuela.backend.reports.dto.StudentRosterResponse;
import com.red_escuela.backend.reports.specialist.StudentConditionResolver;
import com.red_escuela.backend.reports.usecase.regularnotattending.GetRegularNotAttendingService;
import com.red_escuela.backend.reports.usecase.regularnotattending.RegularNotAttendingFilter;
import com.red_escuela.backend.reports.usecase.studentroster.GetStudentRosterService;
import com.red_escuela.backend.reports.usecase.studentroster.StudentRosterFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StudentRosterUseCasesTest {

    private static final Long REGULAR_NO_SECTIONS = 1L;
    private static final Long REGULAR_ATTENDING = 2L;
    private static final Long FREE_ATTENDING = 3L;
    private static final Long PAUSED_NO_SECTIONS = 4L;

    private StudentRosterReader reader;
    private GetStudentRosterService rosterService;
    private GetRegularNotAttendingService notAttendingService;

    @BeforeEach
    void setUp() {
        reader = mock(StudentRosterReader.class);
        AttendanceStandingFinder finder = mock(AttendanceStandingFinder.class);
        when(finder.ofProgramSectionEnrollments(anyCollection())).thenReturn(Map.of(
                200L, new AttendanceStandingView(true, false), 300L, new AttendanceStandingView(true, true)));
        StudentConditionResolver resolver = new StudentConditionResolver(finder);
        rosterService = new GetStudentRosterService(reader, resolver);
        notAttendingService = new GetRegularNotAttendingService(reader, resolver);
        when(reader.read(any(StudentRosterQuery.class))).thenReturn(List.of(
                row(REGULAR_NO_SECTIONS, "Álvarez", false, List.of()),
                row(REGULAR_ATTENDING, "Benítez", false, List.of(200L)),
                row(FREE_ATTENDING, "Castro", false, List.of(300L)),
                row(PAUSED_NO_SECTIONS, "Díaz", true, List.of())));
    }

    private StudentRosterRowView row(Long enrollmentId, String lastname, boolean paused, List<Long> sections) {
        return new StudentRosterRowView(enrollmentId, enrollmentId, lastname, "Ana", "30" + enrollmentId, "C1", 2025, paused, sections);
    }

    private StudentRosterFilter rosterFilter(String condition) {
        return new StudentRosterFilter(7L, null, null, null, condition, null);
    }

    private List<Long> enrollmentIds(StudentRosterResponse response) {
        return response.items().stream().map(StudentRosterResponse.Row::enrollmentId).toList();
    }

    @Test
    void rosterDefaultsToRegularStudents() {
        StudentRosterResponse response = rosterService.getStudentRoster(rosterFilter(null), 0, 50);

        assertThat(enrollmentIds(response)).containsExactly(REGULAR_NO_SECTIONS, REGULAR_ATTENDING);
        assertThat(response.totalElements()).isEqualTo(2);
    }

    @Test
    void rosterWithNotRegularConditionListsPausedAndFreeStudents() {
        StudentRosterResponse response = rosterService.getStudentRoster(rosterFilter("NOT_REGULAR"), 0, 50);

        assertThat(enrollmentIds(response)).containsExactly(FREE_ATTENDING, PAUSED_NO_SECTIONS);
    }

    @Test
    void rosterWithAllConditionListsEveryoneWithConditionAndActiveSubjectCount() {
        StudentRosterResponse response = rosterService.getStudentRoster(rosterFilter("ALL"), 0, 50);

        assertThat(enrollmentIds(response)).containsExactly(REGULAR_NO_SECTIONS, REGULAR_ATTENDING, FREE_ATTENDING, PAUSED_NO_SECTIONS);
        assertThat(response.items().get(1).condition()).isEqualTo("REGULAR");
        assertThat(response.items().get(1).activeSubjectCount()).isEqualTo(1);
        assertThat(response.items().get(2).condition()).isEqualTo("NOT_REGULAR");
    }

    @Test
    void rosterPagesTheFilteredRows() {
        StudentRosterResponse response = rosterService.getStudentRoster(rosterFilter("ALL"), 1, 3);

        assertThat(enrollmentIds(response)).containsExactly(PAUSED_NO_SECTIONS);
        assertThat(response.totalElements()).isEqualTo(4);
    }

    @Test
    void regularNotAttendingExcludesStudentsWithAnActiveSection() {
        RegularNotAttendingResponse response = notAttendingService
                .getRegularNotAttending(new RegularNotAttendingFilter(7L, null, null, null, null), 0, 50);

        assertThat(response.items()).extracting(RegularNotAttendingResponse.Row::enrollmentId).containsExactly(REGULAR_NO_SECTIONS);
    }

    @Test
    void regularNotAttendingExcludesPausedStudents() {
        RegularNotAttendingResponse response = notAttendingService
                .getRegularNotAttending(new RegularNotAttendingFilter(7L, null, null, null, null), 0, 50);

        assertThat(response.items()).extracting(RegularNotAttendingResponse.Row::enrollmentId).doesNotContain(PAUSED_NO_SECTIONS);
        assertThat(response.totalElements()).isEqualTo(1);
    }
}

package com.red_escuela.backend.enrollment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.academicstructure.api.SubjectStudentActivity;
import com.red_escuela.backend.enrollment.api.CourseworkEntry;
import com.red_escuela.backend.enrollment.api.SubjectApprovalLookup;
import com.red_escuela.backend.enrollment.api.SubjectStanding;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.shared.domain.Grade;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CurriculumPlanEnrollmentActivityLookupTest {

    private static final long PLAN_ID = 7L;
    private static final long ANATOMY = 1L;
    private static final long MATH = 2L;

    private static SubjectStanding standing(EnrollmentStatus... statuses) {
        List<CourseworkEntry> coursework = java.util.Arrays.stream(statuses)
                .map(status -> new CourseworkEntry(status, status == EnrollmentStatus.APPROVED
                        ? Grade.of(new BigDecimal("8")) : null, 1L))
                .toList();
        return new SubjectStanding(coursework, null);
    }

    private static Map<Long, SubjectStudentActivity> countWith(Map<Long, Map<Long, SubjectStanding>> standings) {
        ProgramEnrollmentRepository enrollments = mock(ProgramEnrollmentRepository.class);
        SubjectApprovalLookup approvals = mock(SubjectApprovalLookup.class);
        when(enrollments.findIdsByPlanIdAndStatusIn(any(), any())).thenReturn(List.of(10L, 11L, 12L, 13L));
        when(approvals.findStandings(any(), any(), any())).thenReturn(standings);
        return new CurriculumPlanEnrollmentActivityLookup(enrollments, approvals)
                .countStudentsBySubject(PLAN_ID, List.of(ANATOMY, MATH));
    }

    @Test
    void approvedAndRegularOrAttendingStudentsAreCountedSeparatelyPerSubject() {
        Map<Long, SubjectStudentActivity> activity = countWith(Map.of(
                10L, Map.of(ANATOMY, standing(EnrollmentStatus.APPROVED)),
                11L, Map.of(ANATOMY, standing(EnrollmentStatus.REGULAR), MATH, standing(EnrollmentStatus.IN_PROGRESS)),
                12L, Map.of(ANATOMY, standing(EnrollmentStatus.ENROLLED)),
                13L, Map.of(ANATOMY, standing(EnrollmentStatus.APPROVAL_PENDING), MATH, standing(EnrollmentStatus.FAILED))));

        assertThat(activity.get(ANATOMY)).isEqualTo(new SubjectStudentActivity(1, 3));
        assertThat(activity.get(MATH)).isEqualTo(new SubjectStudentActivity(0, 1));
    }

    @Test
    void aStudentWhoApprovedAfterBeingRegularCountsOnlyAsApproved() {
        Map<Long, SubjectStudentActivity> activity = countWith(Map.of(
                10L, Map.of(ANATOMY, standing(EnrollmentStatus.REGULAR, EnrollmentStatus.APPROVED))));

        assertThat(activity.get(ANATOMY)).isEqualTo(new SubjectStudentActivity(1, 0));
    }

    @Test
    void subjectsWithoutAnyStudentAreAbsent() {
        Map<Long, SubjectStudentActivity> activity = countWith(Map.of());

        assertThat(activity).isEmpty();
    }
}

package com.red_escuela.backend.evaluation.policy;

import com.red_escuela.backend.evaluation.domain.TeacherSectionPendingKind;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class TeacherSectionPendingPolicyTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 11);

    private static TeacherSectionPendingPolicy.Facts facts(boolean program, String status, LocalDate deadline,
            Integer grades, LocalDate untaken) {
        return new TeacherSectionPendingPolicy.Facts(program, status, deadline, TODAY.minusDays(3), TODAY.minusDays(2), TODAY,
                grades, grades == null ? null : "1er parcial", untaken);
    }

    @Test
    void draftPastItsDeadlineIsLateAndWinsOverEverythingElse() {
        var outcome = TeacherSectionPendingPolicy.resolve(facts(true, "DRAFT", TODAY.minusDays(1), 4, TODAY.minusDays(1)));

        assertThat(outcome.kind()).isEqualTo(TeacherSectionPendingKind.LATE);
        assertThat(outcome.date()).isEqualTo(TODAY.minusDays(1));
    }

    @Test
    void draftOnItsDeadlineDayIsNotLate() {
        var outcome = TeacherSectionPendingPolicy.resolve(facts(true, "DRAFT", TODAY, null, null));

        assertThat(outcome.kind()).isEqualTo(TeacherSectionPendingKind.UP_TO_DATE);
    }

    @Test
    void courseSectionsAreNeverLate() {
        var outcome = TeacherSectionPendingPolicy.resolve(facts(false, "DRAFT", TODAY.minusDays(30), null, null));

        assertThat(outcome.kind()).isEqualTo(TeacherSectionPendingKind.UP_TO_DATE);
    }

    @Test
    void rejectedCarriesTheReviewDate() {
        var outcome = TeacherSectionPendingPolicy.resolve(facts(true, "REJECTED", null, 2, null));

        assertThat(outcome.kind()).isEqualTo(TeacherSectionPendingKind.REJECTED);
        assertThat(outcome.date()).isEqualTo(TODAY.minusDays(2));
    }

    @Test
    void unpublishedGradesCarryCountAndLabelAndBeatAttendance() {
        var outcome = TeacherSectionPendingPolicy.resolve(facts(true, "APPROVED", null, 22, TODAY.minusDays(1)));

        assertThat(outcome.kind()).isEqualTo(TeacherSectionPendingKind.GRADES_UNPUBLISHED);
        assertThat(outcome.count()).isEqualTo(22);
        assertThat(outcome.assessmentName()).isEqualTo("1er parcial");
    }

    @Test
    void untakenAttendanceCarriesTheClassDate() {
        var outcome = TeacherSectionPendingPolicy.resolve(facts(true, "APPROVED", null, null, TODAY.minusDays(2)));

        assertThat(outcome.kind()).isEqualTo(TeacherSectionPendingKind.ATTENDANCE_PENDING);
        assertThat(outcome.date()).isEqualTo(TODAY.minusDays(2));
    }

    @Test
    void submittedConfigurationAwaitsDirectionWithTheSubmissionDate() {
        var outcome = TeacherSectionPendingPolicy.resolve(facts(true, "PENDING_APPROVAL", null, null, null));

        assertThat(outcome.kind()).isEqualTo(TeacherSectionPendingKind.AWAITING_DIRECTION);
        assertThat(outcome.date()).isEqualTo(TODAY.minusDays(3));
    }

    @Test
    void sectionWithNothingPendingIsUpToDate() {
        var outcome = TeacherSectionPendingPolicy.resolve(facts(true, "APPROVED", null, 0, null));

        assertThat(outcome.kind()).isEqualTo(TeacherSectionPendingKind.UP_TO_DATE);
        assertThat(outcome.kind().requiresAttention()).isFalse();
    }

    @Test
    void onlyTheFirstFourKindsRequireAttention() {
        assertThat(TeacherSectionPendingKind.ATTENDANCE_PENDING.requiresAttention()).isTrue();
        assertThat(TeacherSectionPendingKind.AWAITING_DIRECTION.requiresAttention()).isFalse();
    }
}

package com.red_escuela.backend.enrollment.specialist;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.academicstructure.api.PlanMappingItemView;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingKind;
import com.red_escuela.backend.enrollment.api.CourseworkEntry;
import com.red_escuela.backend.enrollment.api.SubjectStanding;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.plantransition.EnrollmentPlanTransitionItem;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionItemOutcome;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.enrollment.policy.PendingState;
import com.red_escuela.backend.enrollment.policy.PendingSubjectView;
import com.red_escuela.backend.enrollment.policy.TransitionCourseStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class EnrollmentPlanTransitionItemAssemblerTest {

    private static final LocalDate APPROVED_ON = LocalDate.of(2025, 12, 10);

    private final EnrollmentPlanTransitionItemAssembler assembler = new EnrollmentPlanTransitionItemAssembler();

    @Test
    void aTransferredApprovalKeepsTheOriginalDateAndGrade() {
        SubjectStanding approved = new SubjectStanding(List.of(
                new CourseworkEntry(EnrollmentStatus.APPROVED, Grade.of(BigDecimal.valueOf(8)), 1L, APPROVED_ON)), null);

        List<EnrollmentPlanTransitionItem> items = assembler.itemsOf(
                List.of(PendingSubjectView.settled(20L, "New", PendingState.TRANSFERRED)),
                List.of(mapping(10L, 20L, false)), Map.of(10L, approved), Map.of(), Set.of());

        assertThat(items).singleElement().satisfies(item -> {
            assertThat(item.outcome()).isEqualTo(PlanTransitionItemOutcome.TRANSFERRED_APPROVAL);
            assertThat(item.sourceSubjectId()).isEqualTo(10L);
            assertThat(item.approvedOn()).isEqualTo(APPROVED_ON);
            assertThat(item.grade()).isEqualTo(Grade.of(BigDecimal.valueOf(8)));
            assertThat(item.legacyPrerequisites()).isFalse();
        });
    }

    @Test
    void aRegularSubjectWithCarriedRegularityMovesToItsReplacementUnderTheOldRules() {
        List<EnrollmentPlanTransitionItem> items = assembler.itemsOf(
                List.of(PendingSubjectView.settled(20L, "New", PendingState.NEWLY_REQUIRED)),
                List.of(mapping(10L, 20L, true)), Map.of(),
                Map.of(10L, TransitionCourseStatus.REGULAR_FINAL_PENDING), Set.of());

        assertThat(items).singleElement().satisfies(item -> {
            assertThat(item.subjectId()).isEqualTo(20L);
            assertThat(item.sourceSubjectId()).isEqualTo(10L);
            assertThat(item.outcome()).isEqualTo(PlanTransitionItemOutcome.REGULARITY_CARRIED);
            assertThat(item.legacyPrerequisites()).isTrue();
        });
    }

    @Test
    void openCourseworkAndOpenExamBoardsKeepTheOldPrerequisites() {
        List<EnrollmentPlanTransitionItem> items = assembler.itemsOf(
                List.of(PendingSubjectView.settled(10L, "Current", PendingState.NO_LONGER_REQUIRED)), List.of(),
                Map.of(), Map.of(10L, TransitionCourseStatus.IN_PROGRESS), Set.of(11L));

        assertThat(items).extracting(EnrollmentPlanTransitionItem::subjectId, EnrollmentPlanTransitionItem::outcome,
                        EnrollmentPlanTransitionItem::legacyPrerequisites)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(10L, PlanTransitionItemOutcome.NO_LONGER_REQUIRED, true),
                        org.assertj.core.groups.Tuple.tuple(11L, PlanTransitionItemOutcome.LEGACY_FINAL_ALLOWED, true));
    }

    private PlanMappingItemView mapping(Long from, Long to, boolean carryRegularity) {
        return new PlanMappingItemView(from, to, PlanMappingKind.REPLACED, null, carryRegularity, null);
    }
}

package com.red_escuela.backend.academicstructure.domain;

import com.red_escuela.backend.academicstructure.api.StudentPlanStanding;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PlanCorrectionImpactTest {

    private static StudentPlanStanding standing(long enrollmentId, Set<Long> evaluated,
            Map<Long, List<String>> unmet, boolean graduationEligible) {
        return new StudentPlanStanding(enrollmentId, 7L, evaluated, unmet, graduationEligible);
    }

    @Test
    void givenNoStudents_whenComparing_thenEveryGroupIsEmpty() {
        PlanCorrectionImpact impact = PlanCorrectionImpact.between(List.of(), List.of());

        assertThat(impact.canNowEnroll()).isEmpty();
        assertThat(impact.nowFailing()).isEmpty();
        assertThat(impact.graduationBroken()).isEmpty();
        assertThat(impact.unchanged()).isZero();
    }

    @Test
    void givenIdenticalStandings_whenComparing_thenEveryoneIsUnchanged() {
        StudentPlanStanding same = standing(1L, Set.of(10L), Map.of(10L, List.of("Anatomía")), true);

        PlanCorrectionImpact impact = PlanCorrectionImpact.between(List.of(same), List.of(same));

        assertThat(impact.unchanged()).isEqualTo(1);
        assertThat(impact.canNowEnroll()).isEmpty();
    }

    @Test
    void givenPrerequisiteRemoved_whenComparing_thenStudentCanNowEnroll() {
        StudentPlanStanding before = standing(1L, Set.of(10L), Map.of(10L, List.of("Anatomía")), true);
        StudentPlanStanding after = standing(1L, Set.of(10L), Map.of(), true);

        PlanCorrectionImpact impact = PlanCorrectionImpact.between(List.of(before), List.of(after));

        assertThat(impact.canNowEnroll()).hasSize(1);
        assertThat(impact.canNowEnroll().get(0).subjects()).extracting(PlanCorrectionImpact.SubjectImpact::subjectId)
                .containsExactly(10L);
        assertThat(impact.unchanged()).isZero();
    }

    @Test
    void givenPrerequisiteAdded_whenComparing_thenStudentNowFailsWithTheMissingSubjectName() {
        StudentPlanStanding before = standing(1L, Set.of(10L), Map.of(), true);
        StudentPlanStanding after = standing(1L, Set.of(10L), Map.of(10L, List.of("Fisiología")), true);

        PlanCorrectionImpact impact = PlanCorrectionImpact.between(List.of(before), List.of(after));

        assertThat(impact.nowFailing()).hasSize(1);
        assertThat(impact.nowFailing().get(0).subjects().get(0).missingPrerequisiteNames()).containsExactly("Fisiología");
    }

    @Test
    void givenCreditsRaised_whenComparing_thenGraduationBrokenListsTheStudent() {
        StudentPlanStanding before = standing(1L, Set.of(), Map.of(), true);
        StudentPlanStanding after = standing(1L, Set.of(), Map.of(), false);

        PlanCorrectionImpact impact = PlanCorrectionImpact.between(List.of(before), List.of(after));

        assertThat(impact.graduationBroken()).hasSize(1);
        assertThat(impact.unchanged()).isZero();
    }

    @Test
    void givenSubjectOnlyAfterTheCorrection_whenComparing_thenItIsNotCompared() {
        StudentPlanStanding before = standing(1L, Set.of(), Map.of(), false);
        StudentPlanStanding after = standing(1L, Set.of(99L), Map.of(99L, List.of("Anatomía")), false);

        PlanCorrectionImpact impact = PlanCorrectionImpact.between(List.of(before), List.of(after));

        assertThat(impact.nowFailing()).isEmpty();
        assertThat(impact.unchanged()).isEqualTo(1);
    }

    @Test
    void givenStudentInTwoGroups_whenComparing_thenItIsCountedOnceAsChanged() {
        StudentPlanStanding before = standing(1L, Set.of(10L, 11L), Map.of(10L, List.of("A")), true);
        StudentPlanStanding after = standing(1L, Set.of(10L, 11L), Map.of(11L, List.of("B")), false);
        StudentPlanStanding bystander = standing(2L, Set.of(10L), Map.of(), true);

        PlanCorrectionImpact impact = PlanCorrectionImpact.between(List.of(before, bystander), List.of(after, bystander));

        assertThat(impact.canNowEnroll()).hasSize(1);
        assertThat(impact.nowFailing()).hasSize(1);
        assertThat(impact.graduationBroken()).hasSize(1);
        assertThat(impact.unchanged()).isEqualTo(1);
    }
}

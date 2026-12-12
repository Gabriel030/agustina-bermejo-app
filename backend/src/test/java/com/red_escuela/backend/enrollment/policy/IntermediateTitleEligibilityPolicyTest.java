package com.red_escuela.backend.enrollment.policy;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class IntermediateTitleEligibilityPolicyTest {

    private static final LocalDate MARCH = LocalDate.of(2026, 3, 10);
    private static final LocalDate JUNE = LocalDate.of(2026, 6, 20);
    private static final LocalDate NOVEMBER = LocalDate.of(2026, 11, 5);

    private final IntermediateTitleEligibilityPolicy policy = new IntermediateTitleEligibilityPolicy();

    private PlanEntryApproval entry(long id, int credits, boolean approved, LocalDate approvedOn) {
        return new PlanEntryApproval(id, id + 100, "Materia " + id, credits, approved, approvedOn);
    }

    private IntermediateTitleRequirement title(Integer minCredits, Long... requiredIds) {
        return new IntermediateTitleRequirement(1L, "Técnico", LocalDate.of(2026, 1, 1), null, minCredits,
                Set.of(requiredIds));
    }

    @Test
    void eligibleWhenEveryRequiredSubjectIsApprovedAndSinceTheLatestApproval() {
        List<PlanEntryApproval> entries = List.of(entry(1, 4, true, MARCH), entry(2, 4, true, JUNE), entry(3, 4, false, null));

        IntermediateTitleEligibility result = policy.evaluate(title(null, 1L, 2L), entries);

        assertThat(result.eligible()).isTrue();
        assertThat(result.eligibleSince()).isEqualTo(JUNE);
        assertThat(result.missingSubjects()).isEmpty();
    }

    @Test
    void notEligibleListsTheMissingRequiredSubjects() {
        List<PlanEntryApproval> entries = List.of(entry(1, 4, true, MARCH), entry(2, 4, false, null));

        IntermediateTitleEligibility result = policy.evaluate(title(null, 1L, 2L), entries);

        assertThat(result.eligible()).isFalse();
        assertThat(result.eligibleSince()).isNull();
        assertThat(result.missingSubjects()).extracting(PlanEntryApproval::programSubjectId).containsExactly(2L);
    }

    @Test
    void creditsOnlyTitleReportsMissingCreditsAndBecomesEligibleOnTheDateTheThresholdIsCrossed() {
        List<PlanEntryApproval> entries = List.of(entry(1, 4, true, MARCH), entry(2, 4, true, JUNE),
                entry(3, 4, true, NOVEMBER));

        IntermediateTitleEligibility partial = policy.evaluate(title(16), entries);
        IntermediateTitleEligibility reached = policy.evaluate(title(8), entries);

        assertThat(partial.eligible()).isFalse();
        assertThat(partial.accumulatedCredits()).isEqualTo(12);
        assertThat(partial.missingCredits()).isEqualTo(4);
        assertThat(reached.eligible()).isTrue();
        assertThat(reached.eligibleSince()).isEqualTo(JUNE);
    }

    @Test
    void creditsOfATitleWithSubjectsCountOnlyItsOwnSubjectsAndTheLaterMilestoneWins() {
        List<PlanEntryApproval> entries = List.of(entry(1, 4, true, NOVEMBER), entry(2, 4, true, MARCH),
                entry(3, 4, true, JUNE));

        IntermediateTitleEligibility partial = policy.evaluate(title(8, 1L), entries);
        IntermediateTitleEligibility enough = policy.evaluate(title(8, 1L, 2L), entries);

        assertThat(partial.eligible()).isFalse();
        assertThat(partial.accumulatedCredits()).isEqualTo(4);
        assertThat(partial.missingCredits()).isEqualTo(4);
        assertThat(enough.eligible()).isTrue();
        assertThat(enough.eligibleSince()).isEqualTo(NOVEMBER);
    }

    @Test
    void approvedSubjectsWithoutRecordedDateMakeEligibilityDateUnknown() {
        List<PlanEntryApproval> entries = List.of(entry(1, 4, true, null), entry(2, 4, true, JUNE));

        IntermediateTitleEligibility result = policy.evaluate(title(null, 1L, 2L), entries);

        assertThat(result.eligible()).isTrue();
        assertThat(result.eligibleSince()).isNull();
    }

    @Test
    void titleWhoseRequiredSubjectsLeftThePlanAndHasNoCreditsIsNeverEligible() {
        List<PlanEntryApproval> entries = List.of(entry(1, 4, true, MARCH));

        IntermediateTitleEligibility result = policy.evaluate(title(null, 99L), entries);

        assertThat(result.eligible()).isFalse();
    }

    @Test
    void subjectOutsideTheTitleDoesNotAppearAsMissing() {
        List<PlanEntryApproval> entries = List.of(entry(1, 4, true, MARCH), entry(2, 4, false, null));

        IntermediateTitleEligibility result = policy.evaluate(title(null, 1L), entries);

        assertThat(result.eligible()).isTrue();
        assertThat(result.missingSubjects()).isEmpty();
    }
}

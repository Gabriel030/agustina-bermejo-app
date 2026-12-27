package com.red_escuela.backend.enrollment.policy;

import com.red_escuela.backend.academicstructure.api.PrerequisiteView;
import com.red_escuela.backend.academicstructure.domain.RequirementType;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingKind;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingMergeRule;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PendingCurriculumPolicyTest {

    private static final Long BIOLOGY = 1L;
    private static final Long CHEMISTRY = 2L;
    private static final Long STATISTICS = 3L;

    private final PendingCurriculumPolicy policy = new PendingCurriculumPolicy();

    @Test
    void givenNoSubjectsAndNoHistory_whenEvaluated_thenNothingIsReturned() {
        PendingCurriculumFacts facts = facts(List.of(), List.of(), List.of(), List.of(), false);

        assertThat(policy.evaluate(facts)).isEmpty();
    }

    @Test
    void givenMandatorySubjectNotTaken_whenEvaluatedInCurrentMode_thenItIsRequiredAndEnabled() {
        List<PendingPlanSubject> plan = List.of(subject(BIOLOGY, "Biología"));
        PendingCurriculumFacts facts = facts(plan, plan, List.of(), List.of(), false);

        assertThat(policy.evaluate(facts)).containsExactly(
                PendingSubjectView.required(BIOLOGY, "Biología", PendingState.REQUIRED, PendingAvailability.ENABLED));
    }

    @Test
    void givenApprovedSubject_whenEvaluatedInCurrentMode_thenItIsApproved() {
        List<PendingPlanSubject> plan = List.of(subject(BIOLOGY, "Biología"));
        PendingCurriculumFacts facts = facts(plan, plan, List.of(entry(BIOLOGY, "Biología", PrerequisiteStanding.APPROVED)),
                List.of(), false);

        assertThat(policy.evaluate(facts)).containsExactly(
                PendingSubjectView.settled(BIOLOGY, "Biología", PendingState.APPROVED));
    }

    @Test
    void givenApprovedSubjectPresentInBothPlans_whenSimulated_thenItIsKeptApproved() {
        List<PendingPlanSubject> plan = List.of(subject(BIOLOGY, "Biología"));
        PendingCurriculumFacts facts = facts(plan, plan, List.of(entry(BIOLOGY, "Biología", PrerequisiteStanding.APPROVED)),
                List.of(), true);

        assertThat(policy.evaluate(facts)).containsExactly(
                PendingSubjectView.settled(BIOLOGY, "Biología", PendingState.KEPT_APPROVED));
    }

    @Test
    void givenRequiredSubjectWithUnmetPrerequisite_whenEvaluated_thenItIsBlocked() {
        List<PendingPlanSubject> plan = List.of(subject(BIOLOGY, "Biología"),
                subject(CHEMISTRY, "Química", approvedPrerequisite(BIOLOGY)));
        PendingCurriculumFacts facts = facts(plan, plan, List.of(), List.of(), false);

        assertThat(policy.evaluate(facts)).contains(
                PendingSubjectView.required(CHEMISTRY, "Química", PendingState.REQUIRED, PendingAvailability.BLOCKED));
    }

    @Test
    void givenRequiredSubjectWithMetPrerequisite_whenEvaluated_thenItIsEnabled() {
        List<PendingPlanSubject> plan = List.of(subject(BIOLOGY, "Biología"),
                subject(CHEMISTRY, "Química", approvedPrerequisite(BIOLOGY)));
        PendingCurriculumFacts facts = facts(plan, plan, List.of(entry(BIOLOGY, "Biología", PrerequisiteStanding.APPROVED)),
                List.of(), false);

        assertThat(policy.evaluate(facts)).contains(
                PendingSubjectView.required(CHEMISTRY, "Química", PendingState.REQUIRED, PendingAvailability.ENABLED));
    }

    @Test
    void givenRegularPrerequisiteThatOnlyNeedsRegularity_whenEvaluated_thenItIsEnabled() {
        List<PendingPlanSubject> plan = List.of(subject(BIOLOGY, "Biología"),
                subject(CHEMISTRY, "Química", regularPrerequisite(BIOLOGY)));
        PendingCurriculumFacts facts = facts(plan, plan, List.of(entry(BIOLOGY, "Biología", PrerequisiteStanding.REGULAR)),
                List.of(), false);

        assertThat(policy.evaluate(facts)).contains(
                PendingSubjectView.required(CHEMISTRY, "Química", PendingState.REQUIRED, PendingAvailability.ENABLED));
    }

    @Test
    void givenSubjectAddedByTheTargetPlan_whenSimulated_thenItIsNewlyRequired() {
        List<PendingPlanSubject> previous = List.of(subject(BIOLOGY, "Biología"));
        List<PendingPlanSubject> target = List.of(subject(BIOLOGY, "Biología"), subject(STATISTICS, "Estadística"));
        PendingCurriculumFacts facts = facts(target, previous, List.of(), List.of(), true);

        assertThat(policy.evaluate(facts)).contains(
                PendingSubjectView.required(STATISTICS, "Estadística", PendingState.NEWLY_REQUIRED,
                        PendingAvailability.ENABLED));
    }

    @Test
    void givenApprovedOriginMappedAsEquivalent_whenSimulated_thenDestinationIsTransferred() {
        List<PendingPlanSubject> previous = List.of(subject(BIOLOGY, "Biología"));
        List<PendingPlanSubject> target = List.of(subject(CHEMISTRY, "Química"));
        PendingMappingItem item = item(BIOLOGY, CHEMISTRY, PlanMappingKind.EQUIVALENT, null, false);
        PendingCurriculumFacts facts = facts(target, previous,
                List.of(entry(BIOLOGY, "Biología", PrerequisiteStanding.APPROVED)), List.of(item), true);

        assertThat(policy.evaluate(facts)).containsExactly(
                PendingSubjectView.settled(CHEMISTRY, "Química", PendingState.TRANSFERRED));
    }

    @Test
    void givenReplacedOriginWithoutApprovalTransfer_whenSimulated_thenDestinationIsNewlyRequiredAndOriginIsKeptOutOfPlan() {
        List<PendingPlanSubject> previous = List.of(subject(BIOLOGY, "Biología"));
        List<PendingPlanSubject> target = List.of(subject(CHEMISTRY, "Química"));
        PendingMappingItem item = item(BIOLOGY, CHEMISTRY, PlanMappingKind.REPLACED, null, false);
        PendingCurriculumFacts facts = facts(target, previous,
                List.of(entry(BIOLOGY, "Biología", PrerequisiteStanding.APPROVED)), List.of(item), true);

        assertThat(policy.evaluate(facts)).containsExactlyInAnyOrder(
                PendingSubjectView.required(CHEMISTRY, "Química", PendingState.NEWLY_REQUIRED, PendingAvailability.ENABLED),
                PendingSubjectView.settled(BIOLOGY, "Biología", PendingState.KEPT_OUT_OF_PLAN));
    }

    @Test
    void givenReplacedOriginWithExplicitApprovalTransfer_whenSimulated_thenDestinationIsTransferred() {
        List<PendingPlanSubject> previous = List.of(subject(BIOLOGY, "Biología"));
        List<PendingPlanSubject> target = List.of(subject(CHEMISTRY, "Química"));
        PendingMappingItem item = item(BIOLOGY, CHEMISTRY, PlanMappingKind.REPLACED, true, false);
        PendingCurriculumFacts facts = facts(target, previous,
                List.of(entry(BIOLOGY, "Biología", PrerequisiteStanding.APPROVED)), List.of(item), true);

        assertThat(policy.evaluate(facts)).containsExactly(
                PendingSubjectView.settled(CHEMISTRY, "Química", PendingState.TRANSFERRED));
    }

    @Test
    void givenApprovedSubjectRemovedByTheTargetPlan_whenSimulated_thenItIsKeptOutOfPlan() {
        List<PendingPlanSubject> previous = List.of(subject(BIOLOGY, "Biología"));
        PendingCurriculumFacts facts = facts(List.of(), previous,
                List.of(entry(BIOLOGY, "Biología", PrerequisiteStanding.APPROVED)), List.of(), true);

        assertThat(policy.evaluate(facts)).containsExactly(
                PendingSubjectView.settled(BIOLOGY, "Biología", PendingState.KEPT_OUT_OF_PLAN));
    }

    @Test
    void givenUnapprovedSubjectRemovedByTheTargetPlan_whenSimulated_thenItIsNoLongerRequired() {
        List<PendingPlanSubject> previous = List.of(subject(BIOLOGY, "Biología"));
        PendingCurriculumFacts facts = facts(List.of(), previous, List.of(), List.of(), true);

        assertThat(policy.evaluate(facts)).containsExactly(
                PendingSubjectView.settled(BIOLOGY, "Biología", PendingState.NO_LONGER_REQUIRED));
    }

    @Test
    void givenRegularOriginWithCarryRegularity_whenSimulatedWithApprovedPrerequisiteAtDestination_thenDestinationIsRequiredButCarriesRegularity() {
        List<PendingPlanSubject> previous = List.of(subject(BIOLOGY, "Biología"), subject(STATISTICS, "Estadística"));
        List<PendingPlanSubject> target = List.of(subject(CHEMISTRY, "Química"),
                subject(STATISTICS, "Estadística", regularPrerequisite(CHEMISTRY)));
        PendingMappingItem item = item(BIOLOGY, CHEMISTRY, PlanMappingKind.EQUIVALENT, null, true);
        PendingCurriculumFacts facts = facts(target, previous,
                List.of(entry(BIOLOGY, "Biología", PrerequisiteStanding.REGULAR)), List.of(item), true);

        assertThat(policy.evaluate(facts)).contains(
                PendingSubjectView.required(STATISTICS, "Estadística", PendingState.REQUIRED, PendingAvailability.ENABLED),
                PendingSubjectView.required(CHEMISTRY, "Química", PendingState.NEWLY_REQUIRED, PendingAvailability.ENABLED));
    }

    @Test
    void givenRegularOriginWithoutCarryRegularity_whenSimulated_thenDestinationPrerequisiteIsBlocked() {
        List<PendingPlanSubject> previous = List.of(subject(BIOLOGY, "Biología"), subject(STATISTICS, "Estadística"));
        List<PendingPlanSubject> target = List.of(subject(CHEMISTRY, "Química"),
                subject(STATISTICS, "Estadística", regularPrerequisite(CHEMISTRY)));
        PendingMappingItem item = item(BIOLOGY, CHEMISTRY, PlanMappingKind.EQUIVALENT, null, false);
        PendingCurriculumFacts facts = facts(target, previous,
                List.of(entry(BIOLOGY, "Biología", PrerequisiteStanding.REGULAR)), List.of(item), true);

        assertThat(policy.evaluate(facts)).contains(
                PendingSubjectView.required(STATISTICS, "Estadística", PendingState.REQUIRED, PendingAvailability.BLOCKED));
    }

    @Test
    void givenMergeOfTwoOriginsRequiringAll_whenOnlyOneIsApproved_thenDestinationIsNotTransferred() {
        List<PendingPlanSubject> previous = List.of(subject(BIOLOGY, "Biología"), subject(CHEMISTRY, "Química"));
        List<PendingPlanSubject> target = List.of(subject(STATISTICS, "Estadística"));
        List<PendingMappingItem> items = List.of(
                mergeItem(BIOLOGY, STATISTICS, PlanMappingMergeRule.ALL),
                mergeItem(CHEMISTRY, STATISTICS, PlanMappingMergeRule.ALL));
        PendingCurriculumFacts facts = facts(target, previous,
                List.of(entry(BIOLOGY, "Biología", PrerequisiteStanding.APPROVED)), items, true);

        assertThat(policy.evaluate(facts)).contains(
                PendingSubjectView.required(STATISTICS, "Estadística", PendingState.NEWLY_REQUIRED,
                        PendingAvailability.ENABLED));
    }

    @Test
    void givenMergeOfTwoOriginsAcceptingAny_whenOnlyOneIsApproved_thenDestinationIsTransferred() {
        List<PendingPlanSubject> previous = List.of(subject(BIOLOGY, "Biología"), subject(CHEMISTRY, "Química"));
        List<PendingPlanSubject> target = List.of(subject(STATISTICS, "Estadística"));
        List<PendingMappingItem> items = List.of(
                mergeItem(BIOLOGY, STATISTICS, PlanMappingMergeRule.ANY),
                mergeItem(CHEMISTRY, STATISTICS, PlanMappingMergeRule.ANY));
        PendingCurriculumFacts facts = facts(target, previous,
                List.of(entry(BIOLOGY, "Biología", PrerequisiteStanding.APPROVED)), items, true);

        assertThat(policy.evaluate(facts)).contains(
                PendingSubjectView.settled(STATISTICS, "Estadística", PendingState.TRANSFERRED));
    }

    @Test
    void givenElectiveSubjectNotTaken_whenEvaluated_thenItIsNotListedAsRequired() {
        List<PendingPlanSubject> plan = List.of(new PendingPlanSubject(BIOLOGY, "Biología", true, List.of()));
        PendingCurriculumFacts facts = facts(plan, plan, List.of(), List.of(), false);

        assertThat(policy.evaluate(facts)).isEmpty();
    }

    private static PendingCurriculumFacts facts(List<PendingPlanSubject> evaluated, List<PendingPlanSubject> previous,
            List<PendingHistoryEntry> history, List<PendingMappingItem> mapping, boolean simulation) {
        return new PendingCurriculumFacts(evaluated, previous, history, mapping, simulation);
    }

    private static PendingPlanSubject subject(Long id, String name, PrerequisiteView... prerequisites) {
        return new PendingPlanSubject(id, name, false, List.of(prerequisites));
    }

    private static PendingHistoryEntry entry(Long id, String name, PrerequisiteStanding standing) {
        return new PendingHistoryEntry(id, name, standing);
    }

    private static PrerequisiteView approvedPrerequisite(Long subjectId) {
        return new PrerequisiteView(subjectId, "prereq", RequirementType.APPROVED, "C" + subjectId, null);
    }

    private static PrerequisiteView regularPrerequisite(Long subjectId) {
        return new PrerequisiteView(subjectId, "prereq", RequirementType.PASSED_COURSEWORK, "C" + subjectId, null);
    }

    private static PendingMappingItem item(Long from, Long to, PlanMappingKind kind, Boolean approvalTransfer,
            boolean carryRegularity) {
        return new PendingMappingItem(from, to, kind, approvalTransfer, carryRegularity, null);
    }

    private static PendingMappingItem mergeItem(Long from, Long to, PlanMappingMergeRule rule) {
        return new PendingMappingItem(from, to, PlanMappingKind.EQUIVALENT, null, false, rule);
    }
}

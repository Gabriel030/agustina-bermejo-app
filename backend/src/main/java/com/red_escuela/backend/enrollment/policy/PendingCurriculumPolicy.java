package com.red_escuela.backend.enrollment.policy;

import com.red_escuela.backend.academicstructure.api.PrerequisiteView;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingMergeRule;
import com.red_escuela.backend.enrollment.policy.PendingAvailability;
import com.red_escuela.backend.enrollment.policy.PendingState;
import com.red_escuela.backend.enrollment.policy.PendingSubjectView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class PendingCurriculumPolicy {

    private static final Comparator<PrerequisiteStanding> BY_PROGRESS = Comparator.comparingInt(
            PendingCurriculumPolicy::progressOf);

    private final PrerequisiteRequirementPolicy requirementPolicy = new PrerequisiteRequirementPolicy();

    public List<PendingSubjectView> evaluate(PendingCurriculumFacts facts) {
        Standings standings = Standings.of(facts);
        List<PendingSubjectView> views = new ArrayList<>();
        views.addAll(evaluatedPlanViews(facts, standings));
        views.addAll(keptOutOfPlanViews(facts, standings));
        views.addAll(noLongerRequiredViews(facts, standings));
        return List.copyOf(views);
    }

    private List<PendingSubjectView> evaluatedPlanViews(PendingCurriculumFacts facts, Standings standings) {
        Set<Long> previousIds = idsOf(facts.previousPlan());
        return facts.evaluatedPlan().stream()
                .map(subject -> viewOf(subject, previousIds, facts.simulation(), standings))
                .flatMap(Optional::stream)
                .toList();
    }

    private Optional<PendingSubjectView> viewOf(PendingPlanSubject subject, Set<Long> previousIds,
            boolean simulation, Standings standings) {
        PrerequisiteStanding effective = standings.effectiveOf(subject.subjectId());
        if (effective == PrerequisiteStanding.APPROVED) {
            return Optional.of(PendingSubjectView.settled(subject.subjectId(), subject.subjectName(),
                    approvedStateOf(subject, simulation, standings)));
        }
        if (subject.elective()) {
            return Optional.empty();
        }
        PendingState state = previousIds.contains(subject.subjectId()) ? PendingState.REQUIRED : PendingState.NEWLY_REQUIRED;
        return Optional.of(PendingSubjectView.required(subject.subjectId(), subject.subjectName(), state,
                availabilityOf(subject, standings)));
    }

    private PendingState approvedStateOf(PendingPlanSubject subject, boolean simulation, Standings standings) {
        if (standings.directOf(subject.subjectId()) != PrerequisiteStanding.APPROVED) {
            return PendingState.TRANSFERRED;
        }
        return simulation ? PendingState.KEPT_APPROVED : PendingState.APPROVED;
    }

    private PendingAvailability availabilityOf(PendingPlanSubject subject, Standings standings) {
        boolean allMet = subject.prerequisites().stream().allMatch(prerequisite -> isMet(prerequisite, standings));
        return allMet ? PendingAvailability.ENABLED : PendingAvailability.BLOCKED;
    }

    private boolean isMet(PrerequisiteView prerequisite, Standings standings) {
        PrerequisiteStanding standing = standings.effectiveOf(prerequisite.prerequisiteSubjectId());
        return requirementPolicy.isMet(prerequisite.requirementType(), standing);
    }

    private List<PendingSubjectView> keptOutOfPlanViews(PendingCurriculumFacts facts, Standings standings) {
        Set<Long> evaluatedIds = idsOf(facts.evaluatedPlan());
        Set<Long> transferringOrigins = standings.transferringOrigins(evaluatedIds);
        return facts.history().stream()
                .filter(entry -> entry.standing() == PrerequisiteStanding.APPROVED)
                .filter(entry -> !evaluatedIds.contains(entry.subjectId()))
                .filter(entry -> !transferringOrigins.contains(entry.subjectId()))
                .map(entry -> PendingSubjectView.settled(entry.subjectId(), entry.subjectName(),
                        PendingState.KEPT_OUT_OF_PLAN))
                .toList();
    }

    private List<PendingSubjectView> noLongerRequiredViews(PendingCurriculumFacts facts, Standings standings) {
        Set<Long> evaluatedIds = idsOf(facts.evaluatedPlan());
        return facts.previousPlan().stream()
                .filter(subject -> !subject.elective())
                .filter(subject -> !evaluatedIds.contains(subject.subjectId()))
                .filter(subject -> standings.directOf(subject.subjectId()) != PrerequisiteStanding.APPROVED)
                .map(subject -> PendingSubjectView.settled(subject.subjectId(), subject.subjectName(),
                        PendingState.NO_LONGER_REQUIRED))
                .toList();
    }

    private static Set<Long> idsOf(List<PendingPlanSubject> subjects) {
        return subjects.stream().map(PendingPlanSubject::subjectId).collect(Collectors.toSet());
    }

    private static int progressOf(PrerequisiteStanding standing) {
        return switch (standing) {
            case APPROVED, WAIVED -> 2;
            case REGULAR -> 1;
            case NOT_TAKEN -> 0;
        };
    }

    private static final class Standings {

        private final Map<Long, PrerequisiteStanding> direct;
        private final Map<Long, List<PendingMappingItem>> itemsByDestination;

        private Standings(Map<Long, PrerequisiteStanding> direct, Map<Long, List<PendingMappingItem>> itemsByDestination) {
            this.direct = direct;
            this.itemsByDestination = itemsByDestination;
        }

        static Standings of(PendingCurriculumFacts facts) {
            Map<Long, PrerequisiteStanding> direct = facts.history().stream()
                    .collect(Collectors.toMap(PendingHistoryEntry::subjectId, PendingHistoryEntry::standing,
                            (first, second) -> first));
            Map<Long, List<PendingMappingItem>> itemsByDestination = facts.mapping().stream()
                    .filter(item -> item.toSubjectId() != null && item.fromSubjectId() != null)
                    .collect(Collectors.groupingBy(PendingMappingItem::toSubjectId));
            return new Standings(direct, itemsByDestination);
        }

        PrerequisiteStanding directOf(Long subjectId) {
            return direct.getOrDefault(subjectId, PrerequisiteStanding.NOT_TAKEN);
        }

        PrerequisiteStanding effectiveOf(Long subjectId) {
            PrerequisiteStanding transferred = transferredTo(subjectId);
            return BY_PROGRESS.compare(directOf(subjectId), transferred) >= 0 ? directOf(subjectId) : transferred;
        }

        Set<Long> transferringOrigins(Set<Long> evaluatedIds) {
            return itemsByDestination.entrySet().stream()
                    .filter(entry -> evaluatedIds.contains(entry.getKey()))
                    .flatMap(entry -> entry.getValue().stream())
                    .filter(item -> carriedBy(item) != PrerequisiteStanding.NOT_TAKEN)
                    .map(PendingMappingItem::fromSubjectId)
                    .collect(Collectors.toSet());
        }

        private PrerequisiteStanding transferredTo(Long subjectId) {
            List<PendingMappingItem> items = itemsByDestination.getOrDefault(subjectId, List.of());
            if (items.isEmpty()) {
                return PrerequisiteStanding.NOT_TAKEN;
            }
            List<PrerequisiteStanding> carried = items.stream().map(this::carriedBy).toList();
            boolean requiresAll = items.stream().anyMatch(item -> item.mergeRule() == PlanMappingMergeRule.ALL);
            return requiresAll ? carried.stream().min(BY_PROGRESS).orElseThrow() : carried.stream().max(BY_PROGRESS).orElseThrow();
        }

        private PrerequisiteStanding carriedBy(PendingMappingItem item) {
            PrerequisiteStanding origin = directOf(item.fromSubjectId());
            if (origin == PrerequisiteStanding.APPROVED && item.transfersApproval()) {
                return PrerequisiteStanding.APPROVED;
            }
            if (progressOf(origin) >= 1 && item.carryRegularity()) {
                return PrerequisiteStanding.REGULAR;
            }
            return PrerequisiteStanding.NOT_TAKEN;
        }
    }
}

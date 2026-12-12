package com.red_escuela.backend.enrollment.policy;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class IntermediateTitleEligibilityPolicy {

    private static final Comparator<PlanEntryApproval> OLDEST_FIRST =
            Comparator.comparing(PlanEntryApproval::approvedOn, Comparator.nullsFirst(Comparator.<LocalDate>naturalOrder()));

    public IntermediateTitleEligibility evaluate(IntermediateTitleRequirement requirement,
                                                 List<PlanEntryApproval> planEntries) {
        List<PlanEntryApproval> required = planEntries.stream()
                .filter(entry -> requirement.requiredProgramSubjectIds().contains(entry.programSubjectId()))
                .toList();
        List<PlanEntryApproval> missing = required.stream().filter(entry -> !entry.approved()).toList();
        List<PlanEntryApproval> creditScope = required.isEmpty() ? planEntries : required;
        List<PlanEntryApproval> approved = creditScope.stream().filter(PlanEntryApproval::approved).sorted(OLDEST_FIRST).toList();
        int accumulatedCredits = approved.stream().mapToInt(PlanEntryApproval::credits).sum();
        int missingCredits = requirement.minCredits() == null ? 0 : Math.max(0, requirement.minCredits() - accumulatedCredits);
        boolean hasRequirements = !required.isEmpty() || requirement.minCredits() != null;
        boolean eligible = hasRequirements && missing.isEmpty() && missingCredits == 0;
        return new IntermediateTitleEligibility(requirement.titleId(), requirement.name(), requirement.validFrom(),
                requirement.validTo(), requirement.minCredits(), eligible,
                eligible ? eligibleSince(requirement, required, approved) : null, missing, accumulatedCredits,
                missingCredits);
    }

    private LocalDate eligibleSince(IntermediateTitleRequirement requirement, List<PlanEntryApproval> required,
                                    List<PlanEntryApproval> approvedOldestFirst) {
        List<LocalDate> milestones = new ArrayList<>(required.stream().map(PlanEntryApproval::approvedOn).toList());
        if (requirement.minCredits() != null) {
            milestones.add(creditsReachedOn(requirement.minCredits(), approvedOldestFirst));
        }
        if (milestones.isEmpty() || milestones.stream().anyMatch(date -> date == null)) {
            return null;
        }
        return milestones.stream().max(Comparator.naturalOrder()).orElse(null);
    }

    private LocalDate creditsReachedOn(int minCredits, List<PlanEntryApproval> approvedOldestFirst) {
        int accumulated = 0;
        for (PlanEntryApproval entry : approvedOldestFirst) {
            accumulated += entry.credits();
            if (accumulated >= minCredits) {
                return entry.approvedOn();
            }
        }
        return null;
    }
}

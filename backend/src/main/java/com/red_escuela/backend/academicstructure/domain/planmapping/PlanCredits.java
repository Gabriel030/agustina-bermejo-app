package com.red_escuela.backend.academicstructure.domain.planmapping;

import java.util.Collection;

public record PlanCredits(Integer totalYears, Integer requiredCredits, int availableCredits) {

    public static PlanCredits of(Integer totalYears, Integer requiredCredits, Collection<PlanSubjectEntry> entries) {
        int available = entries.stream().mapToInt(PlanSubjectEntry::credits).sum();
        return new PlanCredits(totalYears, requiredCredits, available);
    }

    public boolean totalsDefined() {
        return totalYears != null && requiredCredits != null;
    }

    public int missingCredits() {
        int required = requiredCredits == null ? 0 : requiredCredits;
        return Math.max(0, required - availableCredits);
    }

    public boolean sufficient() {
        return missingCredits() == 0;
    }
}

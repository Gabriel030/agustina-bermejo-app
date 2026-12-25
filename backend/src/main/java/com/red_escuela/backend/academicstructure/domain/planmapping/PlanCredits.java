package com.red_escuela.backend.academicstructure.domain.planmapping;

import java.util.Collection;

public record PlanCredits(Integer totalYears, Integer requiredCredits, int availableCredits, boolean usesCredits) {

    public PlanCredits(Integer totalYears, Integer requiredCredits, int availableCredits) {
        this(totalYears, requiredCredits, availableCredits, true);
    }

    public static PlanCredits of(Integer totalYears, Integer requiredCredits, Collection<PlanSubjectEntry> entries) {
        return of(totalYears, requiredCredits, true, entries);
    }

    public static PlanCredits of(Integer totalYears, Integer requiredCredits, boolean usesCredits,
                                 Collection<PlanSubjectEntry> entries) {
        int available = entries.stream().mapToInt(PlanSubjectEntry::credits).sum();
        return new PlanCredits(totalYears, requiredCredits, available, usesCredits);
    }

    public boolean totalsDefined() {
        return totalYears != null && (!usesCredits || requiredCredits != null);
    }

    public int missingCredits() {
        if (!usesCredits) {
            return 0;
        }
        int required = requiredCredits == null ? 0 : requiredCredits;
        return Math.max(0, required - availableCredits);
    }

    public boolean sufficient() {
        return missingCredits() == 0;
    }
}

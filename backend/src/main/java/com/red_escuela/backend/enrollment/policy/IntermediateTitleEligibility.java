package com.red_escuela.backend.enrollment.policy;

import java.time.LocalDate;
import java.util.List;

public record IntermediateTitleEligibility(Long titleId, String name, LocalDate validFrom, LocalDate validTo,
                                           Integer minCredits, boolean eligible, LocalDate eligibleSince,
                                           List<PlanEntryApproval> missingSubjects, int accumulatedCredits,
                                           int missingCredits) {
}

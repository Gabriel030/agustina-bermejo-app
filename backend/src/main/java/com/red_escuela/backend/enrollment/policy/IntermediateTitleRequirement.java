package com.red_escuela.backend.enrollment.policy;

import java.time.LocalDate;
import java.util.Set;

public record IntermediateTitleRequirement(Long titleId, String name, LocalDate validFrom, LocalDate validTo,
                                           Integer minCredits, Set<Long> requiredProgramSubjectIds) {
}

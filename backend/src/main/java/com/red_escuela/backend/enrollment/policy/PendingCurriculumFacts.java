package com.red_escuela.backend.enrollment.policy;

import java.util.List;

public record PendingCurriculumFacts(List<PendingPlanSubject> evaluatedPlan, List<PendingPlanSubject> previousPlan,
                                     List<PendingHistoryEntry> history, List<PendingMappingItem> mapping,
                                     boolean simulation) {
}
